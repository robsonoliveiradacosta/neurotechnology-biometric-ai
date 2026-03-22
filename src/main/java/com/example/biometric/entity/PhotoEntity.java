package com.example.biometric.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "photos")
public class PhotoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "face_uuid", nullable = false)
    private FaceEntity face;

    @Column(nullable = false, length = 100)
    private String hash;

    @Column(nullable = false, length = 100)
    private String bucket;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private long size;

    public PhotoEntity() {
    }

    public PhotoEntity(FaceEntity face, String hash, String bucket, String contentType, long size) {
        this.face = face;
        this.hash = hash;
        this.bucket = bucket;
        this.contentType = contentType;
        this.size = size;
    }

    public Long getId() {
        return id;
    }

    public FaceEntity getFace() {
        return face;
    }

    public String getHash() {
        return hash;
    }

    public String getBucket() {
        return bucket;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }
}
