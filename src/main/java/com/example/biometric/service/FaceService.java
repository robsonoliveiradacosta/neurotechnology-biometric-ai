package com.example.biometric.service;

import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.dto.response.FacialFeaturesResponse;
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

    public FacialFeaturesResponse detectFacialFeatures(ImageRequest imageRequest) {
        NFace face = null;
        NBiometricTask task = null;
        try (var biometricClient = new NBiometricClient(); var subject = new NSubject()) {
            face = new NFace();
            face.setFileName(imageRequest.image().uploadedFile().toString());
            subject.getFaces().add(face);
            subject.setMultipleSubjects(true);
            biometricClient.setFacesDetectAllFeaturePoints(true);
            biometricClient.setFacesDetectProperties(true);
            biometricClient.setFacesDetermineGender(true);
            biometricClient.setFacesDetermineAge(true);
            task = biometricClient.createTask(
                    EnumSet.of(NBiometricOperation.DETECT_SEGMENTS, NBiometricOperation.ASSESS_QUALITY), subject);
            biometricClient.performTask(task);
            if (task.getStatus() == NBiometricStatus.OK) {
                logger.infof("Found %d face(s)", face.getObjects().size());
                NLAttributes attributes = face.getObjects().getFirst();
                short age = attributes.getAttributeValue(NBiometricAttributeId.AGE) == 254 ?
                        0 : attributes.getAttributeValue(NBiometricAttributeId.AGE);
                NGender gender = attributes.getGenderConfidence() == (byte) 255 ? null : attributes.getGender();
                short smile = attributes.getAttributeValue(NBiometricAttributeId.SMILE) == 255 ? 0 :
                        attributes.getAttributeValue(NBiometricAttributeId.SMILE);
                short eyesOpen = attributes.getAttributeValue(NBiometricAttributeId.EYES_OPEN) == 255 ? 0 :
                        attributes.getAttributeValue(NBiometricAttributeId.EYES_OPEN);
                short mouthOpen = attributes.getAttributeValue(NBiometricAttributeId.MOUTH_OPEN) == 255 ? 0 :
                        attributes.getAttributeValue(NBiometricAttributeId.MOUTH_OPEN);
                short glasses = attributes.getAttributeValue(NBiometricAttributeId.GLASSES) == 255 ? 0 :
                        attributes.getAttributeValue(NBiometricAttributeId.GLASSES);
                short darkGlasses = attributes.getAttributeValue(NBiometricAttributeId.DARK_GLASSES) == 255 ? 0 :
                        attributes.getAttributeValue(NBiometricAttributeId.DARK_GLASSES);
                return new FacialFeaturesResponse(age, gender, smile, eyesOpen, mouthOpen, glasses, darkGlasses);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (task != null) task.dispose();
            if (face != null) face.dispose();
        }
    }

}
