-- Cuotas y pagos (sección 5.3 de CLAUDE.md).
-- Una cuota (fee) es un mes de un socio. Un pago (payment) es dinero que se aplica a una cuota.
-- Una cuota puede tener varios pagos (pagos parciales).

CREATE TABLE fees (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id      BIGINT         NOT NULL,
    period_start   DATE           NOT NULL,
    period_end     DATE           NOT NULL,   -- vencimiento
    amount_due     NUMERIC(12, 2) NOT NULL,   -- monto del momento: no cambia si después suben los precios
    payment_method VARCHAR(20)    NOT NULL,   -- con el que se fijó el precio
    -- PAID = completa, PARTIAL = con saldo, VOIDED = todos sus pagos fueron anulados (no cuenta)
    status         VARCHAR(10)    NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),

    -- Sin ON DELETE CASCADE: la base impide borrar un socio que tiene cuotas.
    CONSTRAINT fk_fees_member         FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT ck_fees_period         CHECK (period_end > period_start),
    CONSTRAINT ck_fees_amount_due     CHECK (amount_due > 0),
    CONSTRAINT ck_fees_payment_method CHECK (payment_method IN ('CASH', 'TRANSFER', 'MERCADO_PAGO')),
    CONSTRAINT ck_fees_status         CHECK (status IN ('PAID', 'PARTIAL', 'VOIDED'))
);

CREATE INDEX idx_fees_member_period_end ON fees (member_id, period_end DESC);

-- Índice único PARCIAL: un socio no puede tener dos cuotas que arranquen el mismo día,
-- salvo que la anterior esté anulada (para poder cargarla de nuevo bien).
CREATE UNIQUE INDEX uk_fees_member_period_start ON fees (member_id, period_start) WHERE status <> 'VOIDED';

CREATE TABLE payments (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fee_id         BIGINT         NOT NULL,
    paid_at        DATE           NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(20)    NOT NULL,   -- el saldo se puede pagar con otro medio
    voided         BOOLEAN        NOT NULL DEFAULT FALSE,   -- un pago se anula, no se borra
    void_reason    VARCHAR(255),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT fk_payments_fee            FOREIGN KEY (fee_id) REFERENCES fees (id),
    CONSTRAINT ck_payments_amount         CHECK (amount > 0),
    CONSTRAINT ck_payments_payment_method CHECK (payment_method IN ('CASH', 'TRANSFER', 'MERCADO_PAGO')),
    -- Anulado y motivo van siempre juntos.
    CONSTRAINT ck_payments_void_reason    CHECK (voided = (void_reason IS NOT NULL))
);

-- PostgreSQL no crea índices para las claves foráneas: hay que hacerlo a mano.
CREATE INDEX idx_payments_fee ON payments (fee_id);
-- Para la caja del mes.
CREATE INDEX idx_payments_paid_at ON payments (paid_at);
