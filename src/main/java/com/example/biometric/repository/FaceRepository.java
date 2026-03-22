package com.example.biometric.repository;

import com.example.biometric.entity.FaceEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FaceRepository implements PanacheRepository<FaceEntity> {
}
