-- Enlace temporal (QR) para que el socio acepte desde su teléfono que se guarde su foto.
-- Se guarda solo el hash del código, como con las contraseñas: quien lea la base no puede usar un enlace.
-- No es la prueba del consentimiento (esa es photo_consents): al pedir otro, el anterior se borra.

CREATE TABLE consent_links (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id       BIGINT      NOT NULL,
    token_hash      VARCHAR(64) NOT NULL,   -- SHA-256 en hexadecimal
    minor           BOOLEAN     NOT NULL,   -- true = tiene que aceptar un adulto
    expires_at      TIMESTAMPTZ NOT NULL,
    failed_attempts INTEGER     NOT NULL DEFAULT 0,   -- DNI equivocados
    used_at         TIMESTAMPTZ,

    CONSTRAINT fk_consent_links_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT uk_consent_links_token  UNIQUE (token_hash)
);

CREATE INDEX idx_consent_links_member ON consent_links (member_id);

-- El texto exacto que vio quien aceptó desde el teléfono. En papel, el texto está en la hoja firmada.
ALTER TABLE photo_consents ADD COLUMN notice_text TEXT;
ALTER TABLE photo_consents ADD CONSTRAINT ck_photo_consents_notice
    CHECK (method <> 'DIGITAL' OR notice_text IS NOT NULL);
