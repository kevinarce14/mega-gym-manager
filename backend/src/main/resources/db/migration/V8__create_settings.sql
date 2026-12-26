-- Configuración que el dueño puede cambiar desde la aplicación (secciones 5.4 y 5.5 de CLAUDE.md).
-- Hay una sola fila: el CHECK del id impide crear otra.

CREATE TABLE settings (
    id                          BIGINT       PRIMARY KEY DEFAULT 1,
    gym_name                    VARCHAR(80)  NOT NULL,

    -- Estados del socio
    due_soon_days               INTEGER      NOT NULL,   -- "por vencer" si faltan estos días o menos
    inactive_after_months       INTEGER      NOT NULL,   -- "inactivo" si venció hace más de estos meses

    -- Cuándo se sugiere mandar un recordatorio
    reminder_before_days        INTEGER      NOT NULL,   -- desde estos días antes del vencimiento
    reminder_overdue_after_days INTEGER      NOT NULL,   -- si no pagó, desde estos días después...
    reminder_overdue_until_days INTEGER      NOT NULL,   -- ...y hasta estos días después

    -- Mensajes. Variables: {nombre}, {fecha}, {gimnasio} y {saldo} (que ya incluye el signo $)
    before_message              VARCHAR(500) NOT NULL,
    due_message                 VARCHAR(500) NOT NULL,
    overdue_message             VARCHAR(500) NOT NULL,
    balance_message             VARCHAR(500) NOT NULL,

    updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_settings_single_row    CHECK (id = 1),
    CONSTRAINT ck_settings_overdue_range CHECK (reminder_overdue_until_days >= reminder_overdue_after_days)
);

INSERT INTO settings (gym_name, due_soon_days, inactive_after_months,
                      reminder_before_days, reminder_overdue_after_days, reminder_overdue_until_days,
                      before_message, due_message, overdue_message, balance_message)
VALUES ('MEGA GYM', 3, 2, 3, 3, 10,
        '¡Hola {nombre}! Te recordamos que tu cuota de {gimnasio} vence el {fecha}. ¡Te esperamos!',
        '¡Hola {nombre}! Hoy vence tu cuota de {gimnasio}. ¡Te esperamos!',
        '¡Hola {nombre}! Tu cuota de {gimnasio} venció el {fecha}. Cuando puedas, acercate a renovarla. ¡Te esperamos!',
        '¡Hola {nombre}! Te recordamos que tenés un saldo pendiente de {saldo} en {gimnasio}.');
