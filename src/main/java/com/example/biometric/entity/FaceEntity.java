package com.example.biometric.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "faces")
public class FaceEntity {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID uuid;

    @Column(nullable = false)
    private byte[] template;

    @OneToMany(mappedBy = "face", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PhotoEntity> photos = new ArrayList<>();

    public FaceEntity() {
    }

    public FaceEntity(UUID uuid, byte[] template) {
        this.uuid = uuid;
        this.template = template;
    }

    public UUID getUuid() {
        return uuid;
    }

    public byte[] getTemplate() {
        return template;
    }

    public List<PhotoEntity> getPhotos() {
        return photos;
    }
}
