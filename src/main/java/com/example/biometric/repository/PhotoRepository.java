package com.example.biometric.repository;

import com.example.biometric.entity.PhotoEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class PhotoRepository implements PanacheRepository<PhotoEntity> {

    public List<PhotoEntity> findByFaceUuid(UUID faceUuid) {
        return list("face.uuid", faceUuid);
    }
}
