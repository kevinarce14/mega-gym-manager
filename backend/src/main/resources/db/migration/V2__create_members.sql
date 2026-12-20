-- Socios del gimnasio (sección 5.1 de CLAUDE.md).

CREATE TABLE members (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- Obligatorios
    first_name    VARCHAR(80)  NOT NULL,
    last_name     VARCHAR(80)  NOT NULL,
    phone         VARCHAR(20)  NOT NULL,   -- normalizado para WhatsApp: 549 + área sin 0 + número sin 15

    -- Opcionales (se pueden completar otro día)
    dni           VARCHAR(8),              -- solo dígitos; texto para poder buscar por coincidencia parcial
    birth_date    DATE,
    email         VARCHAR(120),
    notes         TEXT,

    -- Foto (la imagen va en otra tabla, en la Etapa 9)
    has_photo     BOOLEAN      NOT NULL DEFAULT FALSE,
    photo_consent BOOLEAN      NOT NULL DEFAULT FALSE,

    joined_at     DATE         NOT NULL,   -- fecha de alta (la completa la app, editable)
    active        BOOLEAN      NOT NULL DEFAULT TRUE,   -- baja lógica

    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_members_dni   UNIQUE (dni),
    CONSTRAINT ck_members_dni   CHECK (dni ~ '^[0-9]{7,8}$'),
    CONSTRAINT ck_members_phone CHECK (phone ~ '^549[0-9]{10}$')
);

CREATE INDEX idx_members_active ON members (active);
