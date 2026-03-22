CREATE TABLE photos (
    id           BIGSERIAL    PRIMARY KEY,
    face_uuid    UUID         NOT NULL REFERENCES faces(uuid),
    hash         VARCHAR(64)  NOT NULL,
    bucket       VARCHAR(255) NOT NULL,
    key          VARCHAR(512) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size         BIGINT       NOT NULL
);
