-- Inicio de sesión con Google (sección 4 de CLAUDE.md). Las dos columnas son opcionales: sin ellas,
-- el usuario entra solo con usuario y contraseña.

ALTER TABLE users
    ADD COLUMN email      VARCHAR(254),   -- la cuenta de Google habilitada, siempre en minúsculas
    ADD COLUMN google_sub VARCHAR(255),   -- id fijo de esa cuenta: se guarda la primera vez que entra
    ADD CONSTRAINT uk_users_email      UNIQUE (email),
    ADD CONSTRAINT uk_users_google_sub UNIQUE (google_sub),
    ADD CONSTRAINT ck_users_email      CHECK (email = lower(email));
