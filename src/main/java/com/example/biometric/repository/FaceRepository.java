package com.example.biometric.repository;

import com.example.biometric.entity.FaceEntity;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class FaceRepository implements PanacheRepositoryBase<FaceEntity, UUID> {
}
