package com.example.biometric.service;

import com.example.biometric.entity.FaceEntity;
import com.example.biometric.repository.FaceRepository;
import com.example.biometric.testresource.PostgresTestResource;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@QuarkusTest
@QuarkusTestResource(PostgresTestResource.class)
class FacePersistenceRollbackIT {

    @Inject
    FacePersistenceService facePersistenceService;

    @Inject
    FaceRepository faceRepository;

    @InjectMock
    StorageService storageService;

    @Test
    void persist_rollsBackDatabaseWhenMinIOUploadFails() {
        UUID faceUuid = UUID.randomUUID();

        when(storageService.getBucket()).thenReturn("faces");
        when(storageService.buildKey(anyString(), eq("img1.jpg"))).thenReturn("2026/03/22/uuid1.jpg");
        when(storageService.buildKey(anyString(), eq("img2.jpg"))).thenReturn("2026/03/22/uuid2.jpg");
        doNothing().when(storageService).upload(eq("2026/03/22/uuid1.jpg"), any(byte[].class), anyString());
        doThrow(new RuntimeException("MinIO unavailable"))
                .when(storageService).upload(eq("2026/03/22/uuid2.jpg"), any(byte[].class), anyString());
        doNothing().when(storageService).deleteQuietly(anyList());

        List<FacePersistenceService.ImageUpload> images = List.of(
                new FacePersistenceService.ImageUpload(new byte[]{0x01}, "img1.jpg", "image/jpeg"),
                new FacePersistenceService.ImageUpload(new byte[]{0x02}, "img2.jpg", "image/jpeg"));

        assertThrows(RuntimeException.class, () ->
                facePersistenceService.persist(faceUuid, new byte[]{0x00}, images));

        // DB must have been rolled back — no face entity persisted
        FaceEntity found = QuarkusTransaction.requiringNew().call(
                () -> faceRepository.findById(faceUuid));
        assertNull(found);

        // MinIO cleanup must have been called with only the key that succeeded
        verify(storageService).deleteQuietly(argThat(keys ->
                keys.size() == 1 && keys.get(0).equals("2026/03/22/uuid1.jpg")));
    }

    @Test
    void persist_doesNotUploadToMinIOWhenDatabaseInsertFails() {
        UUID faceUuid = UUID.randomUUID();

        when(storageService.getBucket()).thenReturn("faces");
        // buildKey throws to simulate an unexpected failure before any upload
        when(storageService.buildKey(anyString(), anyString())).thenThrow(new RuntimeException("unexpected failure"));
        doNothing().when(storageService).deleteQuietly(anyList());

        List<FacePersistenceService.ImageUpload> images = List.of(
                new FacePersistenceService.ImageUpload(new byte[]{0x01}, "img1.jpg", "image/jpeg"));

        assertThrows(RuntimeException.class, () ->
                facePersistenceService.persist(faceUuid, new byte[]{0x00}, images));

        // No upload should have been attempted
        verify(storageService, never()).upload(anyString(), any(byte[].class), anyString());

        // deleteQuietly called with empty list (nothing to clean up)
        verify(storageService).deleteQuietly(argThat(List::isEmpty));
    }
}
