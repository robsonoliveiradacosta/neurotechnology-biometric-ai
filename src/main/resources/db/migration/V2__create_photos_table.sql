CREATE TABLE photos (
    id           BIGSERIAL    PRIMARY KEY,
    face_uuid    UUID         NOT NULL REFERENCES faces(uuid),
    hash         VARCHAR(100) NOT NULL,
    bucket       VARCHAR(100) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size         BIGINT       NOT NULL
);
