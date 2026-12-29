-- Decisiones de cada socio sobre su foto (sección 10 de CLAUDE.md). Es la prueba del consentimiento.
-- Las filas nunca se modifican ni se borran: si el socio cambia de idea se agrega otra, y vale la última.

CREATE TABLE photo_consents (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id      BIGINT      NOT NULL,
    accepted       BOOLEAN     NOT NULL,   -- false = no quiso foto, o retiró su permiso
    decided_on     DATE        NOT NULL,   -- si fue en papel, la fecha de la firma
    method         VARCHAR(10),            -- cómo aceptó
    notice_version INTEGER,                -- qué versión del aviso aceptó
    guardian_name  VARCHAR(160),           -- adulto que aceptó por un menor
    guardian_dni   VARCHAR(8),
    created_at     TIMESTAMPTZ NOT NULL,   -- cuándo se registró

    CONSTRAINT fk_photo_consents_member   FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT ck_photo_consents_method   CHECK (method IN ('PAPER', 'DIGITAL')),
    CONSTRAINT ck_photo_consents_accepted CHECK (NOT accepted OR (method IS NOT NULL AND notice_version IS NOT NULL)),
    CONSTRAINT ck_photo_consents_guardian CHECK ((guardian_name IS NULL) = (guardian_dni IS NULL)),
    CONSTRAINT ck_photo_consents_dni      CHECK (guardian_dni ~ '^[0-9]{7,8}$')
);

CREATE INDEX idx_photo_consents_member ON photo_consents (member_id, id DESC);

-- La casilla anterior no guardaba ni la fecha ni qué se aceptó, así que no sirve como prueba y no se copia.
-- La columna queda por ahora para que la versión anterior siga funcionando mientras se publica esta.
COMMENT ON COLUMN members.photo_consent IS 'Sin uso desde la V10: ver photo_consents';
