-- Rol EMPLOYEE: registra pagos y socios, pero no ve reportes ni configuración (sección 5.9 de CLAUDE.md).

ALTER TABLE users
    DROP CONSTRAINT ck_users_role,
    ADD CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'EMPLOYEE'));
