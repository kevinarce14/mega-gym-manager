-- Venta de bebidas: suma a la caja, sin socio ni control de stock.
-- "drinks" es la lista corta de botones con su precio. Es genérica (sin marcas) y se edita en Configuración.

CREATE TABLE drinks (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(60)    NOT NULL,
    price      NUMERIC(12, 2) NOT NULL,   -- el mismo para todos los medios de pago
    created_at TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_drinks_price CHECK (price > 0)
);

-- Sin distinguir mayúsculas: "Agua chica" y "agua chica" serían dos botones iguales.
CREATE UNIQUE INDEX uk_drinks_name ON drinks (lower(name));

-- Cada venta copia el nombre y lo cobrado, sin apuntar a "drinks": cambiar un precio o quitar una
-- bebida de la lista no modifica lo ya vendido.
CREATE TABLE drink_sales (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sold_at        DATE           NOT NULL,
    drink_name     VARCHAR(60)    NOT NULL,   -- "Otra" si se escribió el monto a mano
    quantity       INTEGER        NOT NULL,
    amount         NUMERIC(12, 2) NOT NULL,   -- total cobrado, por todas las unidades
    payment_method VARCHAR(20)    NOT NULL,
    voided         BOOLEAN        NOT NULL DEFAULT FALSE,   -- se anula, no se borra
    void_reason    VARCHAR(255),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_drink_sales_quantity       CHECK (quantity > 0),
    CONSTRAINT ck_drink_sales_amount         CHECK (amount > 0),
    CONSTRAINT ck_drink_sales_payment_method CHECK (payment_method IN ('CASH', 'TRANSFER', 'MERCADO_PAGO')),
    CONSTRAINT ck_drink_sales_void_reason    CHECK (voided = (void_reason IS NOT NULL))
);

-- Para la caja del mes.
CREATE INDEX idx_drink_sales_sold_at ON drink_sales (sold_at);

INSERT INTO drinks (name, price) VALUES
    ('Powerade 1,5 L', 3500.00),
    ('Agua grande',    3500.00),
    ('Agua chica',     2000.00);
