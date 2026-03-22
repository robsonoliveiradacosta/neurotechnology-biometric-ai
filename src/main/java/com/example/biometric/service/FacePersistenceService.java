package com.example.biometric.service;

import com.example.biometric.entity.FaceEntity;
import com.example.biometric.entity.PhotoEntity;
import com.example.biometric.repository.FaceRepository;
import com.example.biometric.repository.PhotoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class FacePersistenceService {

    public record ImageUpload(byte[] bytes, String filename, String contentType) {
    }

    @Inject
    FaceRepository faceRepository;

    @Inject
    PhotoRepository photoRepository;

    @Inject
    StorageService storageService;

    @Transactional
    public void persist(UUID subjectUuid, byte[] template, List<ImageUpload> images) {
        List<String> uploadedKeys = new ArrayList<>();
        try {
            FaceEntity faceEntity = new FaceEntity(subjectUuid, template);
            faceRepository.persist(faceEntity);

            for (ImageUpload image : images) {
                String photoId = UUID.randomUUID().toString();
                String key = storageService.buildKey(photoId, image.filename());

                photoRepository.persist(new PhotoEntity(
                        faceEntity, photoId, storageService.getBucket(), key, image.contentType(), image.bytes().length));

                storageService.upload(key, image.bytes(), image.contentType());
                uploadedKeys.add(key);
            }
        } catch (RuntimeException e) {
            storageService.deleteQuietly(uploadedKeys);
            throw e;
        } catch (Exception e) {
            storageService.deleteQuietly(uploadedKeys);
            throw new RuntimeException(e);
        }
    }

    @Transactional
    public List<String> findPhotoUrls(String faceId) {
        return photoRepository.findByFaceUuid(UUID.fromString(faceId)).stream()
                .map(p -> storageService.buildUrl(p.getKey()))
                .toList();
    }

}
