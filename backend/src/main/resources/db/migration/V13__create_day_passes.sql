-- Pago por día: alguien que no es socio (o no importa si lo es) paga solo por entrenar ese día.
-- Va aparte de "payments" porque no tiene socio, cuota ni vencimiento. No se guarda ningún dato de la persona.

CREATE TABLE day_passes (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paid_at        DATE           NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,   -- lo cobrado: no cambia si después sube el precio
    payment_method VARCHAR(20)    NOT NULL,
    voided         BOOLEAN        NOT NULL DEFAULT FALSE,   -- se anula, no se borra
    void_reason    VARCHAR(255),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_day_passes_amount         CHECK (amount > 0),
    CONSTRAINT ck_day_passes_payment_method CHECK (payment_method IN ('CASH', 'TRANSFER', 'MERCADO_PAGO')),
    CONSTRAINT ck_day_passes_void_reason    CHECK (voided = (void_reason IS NOT NULL))
);

-- Para la caja del mes.
CREATE INDEX idx_day_passes_paid_at ON day_passes (paid_at);

-- Historial del precio por día. Funciona como "prices", pero vale lo mismo con cualquier medio de pago.
CREATE TABLE day_pass_prices (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    amount     NUMERIC(12, 2) NOT NULL,
    valid_from DATE           NOT NULL,
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_day_pass_prices_amount CHECK (amount > 0)
);

INSERT INTO day_pass_prices (amount, valid_from) VALUES (10000.00, DATE '2026-12-01');
