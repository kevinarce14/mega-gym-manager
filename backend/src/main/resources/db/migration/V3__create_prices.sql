-- Precios de la cuota mensual según el medio de pago (sección 5.2 de CLAUDE.md).
--
-- Es un historial: nunca se edita ni se borra una fila. Cada cambio de precio es una fila nueva.
-- El precio vigente de un medio de pago es el de valid_from más reciente que ya empezó a regir
-- (valid_from <= hoy). Si hay dos el mismo día, gana el último cargado (id más alto).

CREATE TABLE prices (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_method VARCHAR(20)    NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,   -- NUMERIC = decimal exacto (en Java, BigDecimal)
    valid_from     DATE           NOT NULL,   -- desde qué día rige (permite cargar un aumento a futuro)
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_prices_payment_method CHECK (payment_method IN ('CASH', 'TRANSFER', 'MERCADO_PAGO')),
    CONSTRAINT ck_prices_amount         CHECK (amount > 0)
);

-- Para buscar rápido el precio vigente de cada medio de pago.
CREATE INDEX idx_prices_method_valid_from ON prices (payment_method, valid_from DESC, id DESC);

-- Precios iniciales (diciembre 2026). Mercado Pago: a confirmar con el dueño.
INSERT INTO prices (payment_method, amount, valid_from) VALUES
    ('CASH',         55000.00, DATE '2026-12-01'),
    ('TRANSFER',     60000.00, DATE '2026-12-01'),
    ('MERCADO_PAGO', 60000.00, DATE '2026-12-01');
