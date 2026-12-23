-- Usuarios que pueden entrar al sistema (sección 7 de CLAUDE.md).
--
-- En el MVP hay un solo usuario: el dueño (rol ADMIN). Se crea al arrancar la aplicación
-- a partir de las variables de entorno ADMIN_USERNAME y ADMIN_PASSWORD (ver AdminInitializer).
-- La tabla ya admite varios usuarios y roles para cuando haya empleados.

CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,   -- siempre en minúsculas
    password_hash VARCHAR(100) NOT NULL,   -- hash BCrypt (60 caracteres). Nunca la contraseña en texto plano.
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,

    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT ck_users_username CHECK (username = lower(username)),
    CONSTRAINT ck_users_role     CHECK (role IN ('ADMIN'))
);
