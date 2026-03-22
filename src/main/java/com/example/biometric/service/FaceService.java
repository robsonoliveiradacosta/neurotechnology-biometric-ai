package com.example.biometric.service;

import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.dto.response.IdentifyResponse;
import com.neurotec.biometrics.*;
import com.neurotec.biometrics.client.NBiometricClient;
import com.neurotec.biometrics.client.NClusterBiometricConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.EnumSet;
import java.util.UUID;

@ApplicationScoped
public class FaceService {

    @Inject
    Logger logger;

    public EnrollResponse enroll(ImageRequest imageRequest) {
        NFace face = null;
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;
        try (var biometricClient = new NBiometricClient(); var subject = new NSubject()) {
            connection = new NClusterBiometricConnection();
            connection.setHost("192.168.0.46");
            connection.setPort(25452);
            connection.setAdminPort(24932);

            biometricClient.getRemoteConnections().add(connection);

            face = new NFace();
            face.setFileName(imageRequest.image().uploadedFile().toString());
            subject.getFaces().add(face);
            subject.setId(UUID.randomUUID().toString());

            task = biometricClient.createTask(EnumSet.of(NBiometricOperation.ENROLL), subject);

            biometricClient.performTask(task);
            String message;
            if (task.getStatus() == NBiometricStatus.OK) {
                message = String.format("Enrollment successful. Subject ID: %s", subject.getId());
                logger.infof(message);
            } else {
                message = String.format("Enrollment was unsuccessful. Status: %s.", task.getStatus());
                logger.infof(message);
                if (task.getError() != null)
                    logger.error(task.getError().getMessage());
            }
            return new EnrollResponse(message);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (task != null) task.dispose();
            if (connection != null) connection.dispose();
            if (face != null) face.dispose();
        }
    }

    public IdentifyResponse identify(ImageRequest imageRequest) {
        NFace face = null;
        NClusterBiometricConnection connection = null;
        NBiometricTask task = null;
        try (var biometricClient = new NBiometricClient(); var subject = new NSubject()) {
            connection = new NClusterBiometricConnection();
            connection.setHost("192.168.0.46");
            connection.setPort(25452);
            connection.setAdminPort(24932);

            biometricClient.getRemoteConnections().add(connection);

            face = new NFace();
            face.setFileName(imageRequest.image().uploadedFile().toString());
            subject.getFaces().add(face);

            NBiometricStatus templateStatus = biometricClient.createTemplate(subject);
            if (templateStatus != NBiometricStatus.OK) {
                logger.infof("Template extraction failed: %s", templateStatus);
                return new IdentifyResponse("", 0);
            }

            task = biometricClient.createTask(EnumSet.of(NBiometricOperation.IDENTIFY), subject);

            biometricClient.performTask(task);

            if (task.getStatus() != NBiometricStatus.OK) {
                logger.infof("Identification was unsuccessful. Status: %s.", task.getStatus());
                if (task.getError() != null)
                    logger.error(task.getError().getMessage());
                return new IdentifyResponse("", 0);
            }

            NMatchingResult matchingResult = subject.getMatchingResults().getFirst();
            logger.infof("Matched with ID: '%s' with score %d", matchingResult.getId(), matchingResult.getScore());
            return new IdentifyResponse(matchingResult.getId(), matchingResult.getScore());
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (task != null) task.dispose();
            if (connection != null) connection.dispose();
            if (face != null) face.dispose();
        }
    }

}
