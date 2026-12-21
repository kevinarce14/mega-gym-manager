package com.megagym.price;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Datos para cargar un precio nuevo (un aumento, por ejemplo). */
public record PriceRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto tiene que ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El monto puede tener hasta 10 cifras y 2 decimales")
        BigDecimal amount,

        // Opcional: si no se envía, rige desde hoy. No puede ser una fecha pasada (se valida en el service).
        LocalDate validFrom) {
}
