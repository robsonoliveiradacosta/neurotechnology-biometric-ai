package com.example.biometric.service;

import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.neurotec.biometrics.NBiometricStatus;
import com.neurotec.biometrics.NFace;
import com.neurotec.biometrics.NSubject;
import com.neurotec.biometrics.client.NBiometricClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

@ApplicationScoped
public class FaceService {

    @Inject
    Logger logger;

    public EnrollResponse enroll(ImageRequest imageRequest) {
        NSubject subject = null;
        NFace face = null;
        try (var biometricClient = new NBiometricClient()) {
            subject = new NSubject();
            face = new NFace();
            logger.infof("Processing image: %s", imageRequest.image().uploadedFile().toString());
            face.setFileName(imageRequest.image().uploadedFile().toString());
            subject.getFaces().add(face);
            NBiometricStatus status = biometricClient.createTemplate(subject);
            if (status == NBiometricStatus.OK) {
                var message = "Extraction successful";
                try (var buffer = subject.getTemplate().save()) {
                    byte[] byteArray = buffer.toByteArray();
                    logger.info(message);
                    logger.infof("template size: %s", byteArray.length);
                    return new EnrollResponse(message, byteArray.length);
                }
            } else {
                var message = String.format("Extraction failed: %s", status.toString());
                logger.info(message);
                return new EnrollResponse(message, 0);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (face != null) face.dispose();
            if (subject != null) subject.dispose();
        }
    }
}
