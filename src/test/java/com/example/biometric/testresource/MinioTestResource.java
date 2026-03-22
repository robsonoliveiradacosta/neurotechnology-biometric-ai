package com.example.biometric.testresource;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import java.time.Duration;
import java.util.Map;

public class MinioTestResource implements QuarkusTestResourceLifecycleManager {

    private static final String IMAGE = "minio/minio:RELEASE.2025-09-07T16-13-09Z";

    private GenericContainer<?> container;

    @Override
    public Map<String, String> start() {
        container = new GenericContainer<>(IMAGE)
                .withEnv("MINIO_ROOT_USER", "minioadmin")
                .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
                .withCommand("server /data")
                .withExposedPorts(9000)
                .waitingFor(Wait.forHttp("/minio/health/live")
                        .forPort(9000)
                        .withStartupTimeout(Duration.ofSeconds(60)));
        container.start();

        String endpoint = "http://" + container.getHost() + ":" + container.getMappedPort(9000);
        return Map.of(
                "minio.endpoint", endpoint,
                "minio.access-key", "minioadmin",
                "minio.secret-key", "minioadmin",
                "minio.bucket", "faces");
    }

    @Override
    public void stop() {
        if (container != null) container.stop();
    }
}
