-- Foto tipo carnet de cada socio (sección 5.1 de CLAUDE.md).
-- Va en una tabla aparte de members para no traer la imagen cada vez que se consulta un socio.
-- members.has_photo (desde la V2) indica si hay foto sin tener que mirar esta tabla.

CREATE TABLE member_photos (
    member_id    BIGINT      PRIMARY KEY,   -- PK y FK a la vez: como mucho una foto por socio
    content      BYTEA       NOT NULL,      -- los bytes de la imagen
    content_type VARCHAR(20) NOT NULL,
    size_bytes   INTEGER     NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL,      -- también identifica la versión para la caché del navegador

    CONSTRAINT fk_member_photos_member       FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT ck_member_photos_content_type CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp')),
    CONSTRAINT ck_member_photos_size         CHECK (size_bytes = octet_length(content))
);
