package com.example.biometric.service;

import com.example.biometric.dto.request.EnrollRequest;
import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.dto.response.IdentifyResponse;
import com.example.biometric.entity.FaceEntity;
import com.example.biometric.entity.PhotoEntity;
import com.example.biometric.repository.FaceRepository;
import com.example.biometric.repository.PhotoRepository;
import com.neurotec.biometrics.*;
import com.neurotec.biometrics.client.NBiometricClient;
import com.neurotec.biometrics.client.NClusterBiometricConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;

@ApplicationScoped
public class FaceService {

    @Inject
    Logger logger;

    @Inject
    FaceRepository faceRepository;

    @Inject
    PhotoRepository photoRepository;

    @Inject
    StorageService storageService;

    @ConfigProperty(name = "biometric.cluster.host")
    String clusterHost;

    @ConfigProperty(name = "biometric.cluster.port")
    int clusterPort;

    @ConfigProperty(name = "biometric.cluster.admin-port")
    int clusterAdminPort;

    @Transactional
    public EnrollResponse enroll(EnrollRequest enrollRequest) {
        List<NFace> nFaces = new ArrayList<>();
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;
        List<String> uploadedKeys = new ArrayList<>();

        try (var client = new NBiometricClient(); var subject = new NSubject()) {
            connection = buildConnection();
            client.getRemoteConnections().add(connection);

            for (var upload : enrollRequest.images()) {
                var face = new NFace();
                face.setFileName(upload.uploadedFile().toString());
                subject.getFaces().add(face);
                nFaces.add(face);
            }

            UUID subjectUuid = UUID.randomUUID();
            subject.setId(subjectUuid.toString());

            task = client.createTask(EnumSet.of(NBiometricOperation.ENROLL), subject);
            client.performTask(task);

            String message;
            if (task.getStatus() == NBiometricStatus.OK) {
                byte[] template = subject.getTemplateBuffer().toByteArray();

                FaceEntity faceEntity = new FaceEntity(subjectUuid, template);
                faceRepository.persist(faceEntity);

                for (var upload : enrollRequest.images()) {
                    byte[] bytes = Files.readAllBytes(upload.uploadedFile());
                    String hash = sha256Hex(bytes);
                    String contentType = upload.contentType();
                    String key = storageService.buildKey(upload.fileName());

                    PhotoEntity photo = new PhotoEntity(
                            faceEntity, hash, storageService.getBucket(), key, contentType, bytes.length);
                    photoRepository.persist(photo);

                    storageService.upload(key, bytes, contentType);
                    uploadedKeys.add(key);
                }

                message = String.format("Enrollment successful. Subject ID: %s", subjectUuid);
                logger.info(message);
            } else {
                logTaskFailure("Enrollment", task);
                message = String.format("Enrollment was unsuccessful. Status: %s.", task.getStatus());
            }

            return new EnrollResponse(subjectUuid.toString(), message);

        } catch (RuntimeException e) {
            storageService.deleteQuietly(uploadedKeys);
            throw e;
        } catch (Exception e) {
            storageService.deleteQuietly(uploadedKeys);
            throw new RuntimeException(e);
        } finally {
            if (task != null) task.dispose();
            if (connection != null) connection.dispose();
            nFaces.forEach(NFace::dispose);
        }
    }

    @Transactional
    public List<IdentifyResponse> identify(ImageRequest imageRequest) {
        NFace face = null;
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;
        try (var client = new NBiometricClient(); var subject = new NSubject()) {
            connection = buildConnection();
            client.getRemoteConnections().add(connection);

            face = buildFace(imageRequest);
            subject.getFaces().add(face);

            task = client.createTask(EnumSet.of(NBiometricOperation.IDENTIFY), subject);
            client.performTask(task);

            if (task.getStatus() != NBiometricStatus.OK) {
                logTaskFailure("Identification", task);
                return Collections.emptyList();
            }

            return buildIdentifyResults(subject);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            disposeQuietly(task, connection, face);
        }
    }

    private NClusterBiometricConnection buildConnection() {
        var connection = new NClusterBiometricConnection();
        connection.setHost(clusterHost);
        connection.setPort(clusterPort);
        connection.setAdminPort(clusterAdminPort);
        return connection;
    }

    private NFace buildFace(ImageRequest imageRequest) {
        var face = new NFace();
        face.setFileName(imageRequest.image().uploadedFile().toString());
        return face;
    }

    private List<IdentifyResponse> buildIdentifyResults(NSubject subject) {
        List<IdentifyResponse> results = new ArrayList<>();
        for (NMatchingResult match : subject.getMatchingResults()) {
            logger.infof("Matched with ID: '%s' with score %d", match.getId(), match.getScore());
            UUID faceUuid = UUID.fromString(match.getId());
            List<String> photoUrls = photoRepository.findByFaceUuid(faceUuid).stream()
                    .map(p -> storageService.buildUrl(p.getKey()))
                    .toList();
            results.add(new IdentifyResponse(match.getId(), match.getScore(), photoUrls));
        }
        return results;
    }

    private void logTaskFailure(String operation, NBiometricTask task) {
        logger.infof("%s was unsuccessful. Status: %s.", operation, task.getStatus());
        if (task.getError() != null) {
            logger.error(task.getError().getMessage());
        }
    }

    private void disposeQuietly(NBiometricTask task, NClusterBiometricConnection connection, NFace face) {
        if (task != null) task.dispose();
        if (connection != null) connection.dispose();
        if (face != null) face.dispose();
    }

    private String sha256Hex(byte[] bytes) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
