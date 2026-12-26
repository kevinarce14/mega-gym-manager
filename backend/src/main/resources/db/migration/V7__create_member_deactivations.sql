-- Historial de bajas y reactivaciones, para el reporte de altas y bajas (sección 5.6 de CLAUDE.md).
-- Es una tabla y no una columna en members: si un socio se va y vuelve, la baja anterior no se pierde
-- y los reportes de meses pasados no cambian.

CREATE TABLE member_deactivations (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id      BIGINT NOT NULL,
    deactivated_on DATE   NOT NULL,
    reactivated_on DATE,             -- null = sigue dado de baja

    CONSTRAINT fk_member_deactivations_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT ck_member_deactivations_dates  CHECK (reactivated_on >= deactivated_on)
);

-- Un socio puede tener una sola baja abierta. El índice también sirve para encontrarla.
CREATE UNIQUE INDEX uk_member_deactivations_open ON member_deactivations (member_id) WHERE reactivated_on IS NULL;

-- Bajas anteriores a esta tabla: un socio dado de baja no se puede editar, así que su última
-- modificación (updated_at) es justamente la baja.
INSERT INTO member_deactivations (member_id, deactivated_on)
SELECT id, (updated_at AT TIME ZONE 'America/Argentina/Buenos_Aires')::date
FROM members
WHERE NOT active;
