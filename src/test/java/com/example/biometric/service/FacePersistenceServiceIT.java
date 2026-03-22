package com.example.biometric.service;

import com.example.biometric.entity.FaceEntity;
import com.example.biometric.entity.PhotoEntity;
import com.example.biometric.repository.FaceRepository;
import com.example.biometric.repository.PhotoRepository;
import com.example.biometric.testresource.MinioTestResource;
import com.example.biometric.testresource.PostgresTestResource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(PostgresTestResource.class)
@QuarkusTestResource(MinioTestResource.class)
class FacePersistenceServiceIT {

    @Inject
    FacePersistenceService facePersistenceService;

    @Inject
    FaceRepository faceRepository;

    @Inject
    PhotoRepository photoRepository;

    @Test
    void persist_savesFaceAndPhotoToDatabase() {
        UUID faceUuid = UUID.randomUUID();
        byte[] template = {0x01, 0x02, 0x03};
        List<FacePersistenceService.ImageUpload> images = List.of(
                new FacePersistenceService.ImageUpload(new byte[]{(byte) 0xFF, (byte) 0xD8}, "photo.jpg", "image/jpeg"));

        facePersistenceService.persist(faceUuid, template, images);

        FaceEntity face = QuarkusTransaction.requiringNew().call(
                () -> faceRepository.findById(faceUuid));
        assertNotNull(face);
        assertArrayEquals(template, face.getTemplate());

        List<PhotoEntity> photos = QuarkusTransaction.requiringNew().call(
                () -> photoRepository.findByFaceUuid(faceUuid));
        assertEquals(1, photos.size());
        assertEquals("faces", photos.get(0).getBucket());
        assertTrue(photos.get(0).getKey().matches("\\d{4}/\\d{2}/\\d{2}/[a-f0-9-]{36}\\.jpg"));
        assertEquals(photos.get(0).getHash(), photos.get(0).getKey().split("/")[3].split("\\.")[0]);
        assertEquals("image/jpeg", photos.get(0).getContentType());
        assertEquals(2, photos.get(0).getSize());
    }

    @Test
    void persist_multipleImages_savesAllPhotos() {
        UUID faceUuid = UUID.randomUUID();
        List<FacePersistenceService.ImageUpload> images = List.of(
                new FacePersistenceService.ImageUpload(new byte[]{0x01}, "photo1.jpg", "image/jpeg"),
                new FacePersistenceService.ImageUpload(new byte[]{0x02}, "photo2.png", "image/png"));

        facePersistenceService.persist(faceUuid, new byte[]{0x00}, images);

        List<PhotoEntity> photos = QuarkusTransaction.requiringNew().call(
                () -> photoRepository.findByFaceUuid(faceUuid));
        assertEquals(2, photos.size());
    }

    @Test
    void findPhotoUrls_returnsUrlsForPersistedFace() {
        UUID faceUuid = UUID.randomUUID();
        facePersistenceService.persist(faceUuid, new byte[]{0x01},
                List.of(new FacePersistenceService.ImageUpload(new byte[]{(byte) 0xFF}, "face.jpg", "image/jpeg")));

        List<String> urls = facePersistenceService.findPhotoUrls(faceUuid.toString());

        assertEquals(1, urls.size());
        assertTrue(urls.get(0).contains("/faces/"));
        assertTrue(urls.get(0).endsWith(".jpg"));
    }

    @Test
    void findPhotoUrls_returnsEmptyListForUnknownFace() {
        List<String> urls = facePersistenceService.findPhotoUrls(UUID.randomUUID().toString());
        assertTrue(urls.isEmpty());
    }
}
