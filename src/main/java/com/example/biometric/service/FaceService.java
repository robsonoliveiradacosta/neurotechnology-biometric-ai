package com.example.biometric.service;

import com.example.biometric.dto.request.EnrollRequest;
import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.dto.response.IdentifyResponse;
import com.example.biometric.dto.response.MatchLevel;
import com.example.biometric.exception.BiometricOperationException;
import com.neurotec.biometrics.*;
import com.neurotec.biometrics.client.NBiometricClient;
import com.neurotec.biometrics.client.NClusterBiometricConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.nio.file.Files;
import java.util.*;

@ApplicationScoped
public class FaceService {

    @Inject
    Logger logger;

    @Inject
    FacePersistenceService facePersistenceService;

    @ConfigProperty(name = "biometric.cluster.host")
    String clusterHost;

    @ConfigProperty(name = "biometric.cluster.port")
    int clusterPort;

    @ConfigProperty(name = "biometric.cluster.admin-port")
    int clusterAdminPort;

    @ConfigProperty(name = "biometric.matching.threshold", defaultValue = "48")
    int matchingThreshold;

    public EnrollResponse enroll(EnrollRequest enrollRequest) {
        List<NFace> nFaces = new ArrayList<>();
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;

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

            if (task.getStatus() != NBiometricStatus.OK) {
                logTaskFailure("Enrollment", task);
                throw new BiometricOperationException(
                        String.format("Enrollment was unsuccessful. Status: %s.", task.getStatus()));
            }

            byte[] template = subject.getTemplateBuffer().toByteArray();

            List<FacePersistenceService.ImageUpload> uploads = new ArrayList<>();
            for (var upload : enrollRequest.images()) {
                uploads.add(new FacePersistenceService.ImageUpload(
                        Files.readAllBytes(upload.uploadedFile()),
                        upload.fileName(),
                        upload.contentType()));
            }
            facePersistenceService.persist(subjectUuid, template, uploads);

            String message = String.format("Enrollment successful. Subject ID: %s", subjectUuid);
            logger.info(message);

            return new EnrollResponse(subjectUuid.toString(), message);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (task != null) task.dispose();
            if (connection != null) connection.dispose();
            nFaces.forEach(NFace::dispose);
        }
    }

    public List<IdentifyResponse> identify(ImageRequest imageRequest) {
        NFace face = null;
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;
        try (var client = new NBiometricClient(); var subject = new NSubject()) {
            connection = buildConnection();
            client.setMatchingThreshold(matchingThreshold);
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
            List<String> photoUrls = facePersistenceService.findPhotoUrls(match.getId());
            results.add(new IdentifyResponse(match.getId(), match.getScore(), MatchLevel.from(match.getScore()), photoUrls));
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
}
