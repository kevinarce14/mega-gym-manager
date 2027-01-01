-- Alta de empleados con QR (sección 5.9 de CLAUDE.md).

ALTER TABLE users
    ALTER COLUMN username      TYPE VARCHAR(254),     -- el de un empleado es su email
    ALTER COLUMN password_hash DROP NOT NULL,         -- los empleados entran solo con Google
    ADD COLUMN display_name VARCHAR(80),              -- "Juan Pérez": se ve en "Cobró: ..."
    ADD COLUMN pending      BOOLEAN NOT NULL DEFAULT FALSE,   -- usó la invitación y falta que el dueño lo apruebe
    ADD CONSTRAINT ck_users_password CHECK (password_hash IS NOT NULL OR role = 'EMPLOYEE'),
    ADD CONSTRAINT ck_users_pending  CHECK (NOT (pending AND active));

-- El código del QR. Como en consent_links, se guarda solo su hash.
CREATE TABLE employee_invitations (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    employee_name VARCHAR(80) NOT NULL,   -- el que escribió el dueño
    token_hash    VARCHAR(64) NOT NULL,   -- SHA-256 en hexadecimal
    expires_at    TIMESTAMPTZ NOT NULL,
    used_at       TIMESTAMPTZ,

    CONSTRAINT uk_employee_invitations_token UNIQUE (token_hash)
);
