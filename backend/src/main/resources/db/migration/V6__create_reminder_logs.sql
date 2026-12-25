-- Registro de los recordatorios enviados por WhatsApp (sección 5.5 de CLAUDE.md).
-- Sirve para mostrar "Recordatorio enviado hoy" y no volver a sugerir uno que ya se mandó.

CREATE TABLE reminder_logs (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id BIGINT      NOT NULL,
    -- BEFORE = antes de vencer, DUE = el día que vence, OVERDUE = vencida, BALANCE = saldo pendiente
    type      VARCHAR(10) NOT NULL,
    sent_at   TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_reminder_logs_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT ck_reminder_logs_type   CHECK (type IN ('BEFORE', 'DUE', 'OVERDUE', 'BALANCE'))
);

-- Para buscar los recordatorios recientes de un socio.
CREATE INDEX idx_reminder_logs_member_sent_at ON reminder_logs (member_id, sent_at);
