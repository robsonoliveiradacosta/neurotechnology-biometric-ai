package com.example.biometric.service;

import io.minio.*;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class StorageService {

    @Inject
    Logger logger;

    @ConfigProperty(name = "minio.endpoint")
    String endpoint;

    @ConfigProperty(name = "minio.access-key")
    String accessKey;

    @ConfigProperty(name = "minio.secret-key")
    String secretKey;

    @ConfigProperty(name = "minio.bucket")
    String bucket;

    private MinioClient minioClient;

    @PostConstruct
    void init() {
        minioClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                logger.infof("Created MinIO bucket: %s", bucket);
            }
            String policy = String.format(
                    "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":{\"AWS\":[\"*\"]},\"Action\":[\"s3:GetObject\"],\"Resource\":[\"arn:aws:s3:::%s/*\"]}]}",
                    bucket);
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
        } catch (Exception e) {
            logger.warnf("Could not initialize MinIO bucket '%s': %s", bucket, e.getMessage());
        }
    }

    public void upload(String key, byte[] data, String contentType) {
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(new ByteArrayInputStream(data), data.length, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload object to MinIO: " + key, e);
        }
    }

    public void deleteQuietly(List<String> keys) {
        for (String key : keys) {
            try {
                minioClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(bucket)
                        .object(key)
                        .build());
            } catch (Exception e) {
                logger.warnf("Failed to delete object '%s' from MinIO: %s", key, e.getMessage());
            }
        }
    }

    public String buildUrl(String key) {
        return endpoint + "/" + bucket + "/" + key;
    }

    public String buildKey(String photoId, String filename) {
        LocalDate now = LocalDate.now();
        String ext = extractExtension(filename);
        return String.format("%d/%02d/%02d/%s.%s",
                now.getYear(), now.getMonthValue(), now.getDayOfMonth(),
                photoId, ext);
    }

    public String getBucket() {
        return bucket;
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "bin";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
