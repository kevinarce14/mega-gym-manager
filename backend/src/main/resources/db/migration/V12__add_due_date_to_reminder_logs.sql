-- Cada recordatorio de vencimiento se envía una sola vez por cuota (sección 5.5 de CLAUDE.md).
-- Para saberlo se guarda qué vencimiento avisó: cuando el socio paga, cambia el vencimiento y se
-- habilitan otra vez. Queda vacío en los de saldo pendiente, que sí se pueden repetir.

ALTER TABLE reminder_logs ADD COLUMN due_date DATE;

-- Los ya enviados: el vencimiento que tenía el socio en ese momento.
UPDATE reminder_logs log
SET due_date = (SELECT max(fee.period_end)
                FROM fees fee
                WHERE fee.member_id = log.member_id
                  AND fee.status <> 'VOIDED'
                  AND fee.created_at <= log.sent_at)
WHERE log.type <> 'BALANCE';
