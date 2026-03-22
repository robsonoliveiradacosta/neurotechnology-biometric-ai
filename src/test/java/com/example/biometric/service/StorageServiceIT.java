package com.example.biometric.service;

import com.example.biometric.testresource.MinioTestResource;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@QuarkusTestResource(MinioTestResource.class)
class StorageServiceIT {

    @Inject
    StorageService storageService;

    @Test
    void upload_doesNotThrow() {
        String key = storageService.buildKey("abc123", "test.jpg");
        storageService.upload(key, "content".getBytes(), "image/jpeg");
    }

    @Test
    void deleteQuietly_doesNotThrowForUploadedObject() {
        String key = storageService.buildKey("abc123", "test.jpg");
        storageService.upload(key, new byte[]{0x01}, "image/jpeg");
        storageService.deleteQuietly(List.of(key));
    }

    @Test
    void deleteQuietly_doesNotThrowForNonExistentKey() {
        storageService.deleteQuietly(List.of("non/existent/key.jpg"));
    }

    @Test
    void buildKey_matchesExpectedPattern() {
        String photoId = UUID.randomUUID().toString();
        String key = storageService.buildKey(photoId, "photo.jpg");
        assertTrue(key.matches("\\d{4}/\\d{2}/\\d{2}/.+\\.jpg"),
                "Key '" + key + "' does not match expected pattern YYYY/MM/DD/<uuid>.ext");
        assertTrue(key.contains(photoId));
    }

    @Test
    void buildUrl_containsBucketAndKey() {
        String key = "2026/03/22/some-uuid.jpg";
        String url = storageService.buildUrl(key);
        assertTrue(url.contains("/faces/"));
        assertTrue(url.contains(key));
    }
}
