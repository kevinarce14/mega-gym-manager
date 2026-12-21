package com.megagym.fee;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Datos para registrar una o más cuotas nuevas con su primer pago. */
public record FeeRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        // Opcional: si no se envía, es 1
        @Min(value = 1, message = "La cantidad de meses tiene que ser al menos 1")
        @Max(value = 12, message = "Se pueden pagar hasta 12 meses juntos")
        Integer months,

        // Lo que entregó el socio. Opcional: si no se envía, pagó todo.
        @Positive(message = "El monto tiene que ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El monto puede tener hasta 10 cifras y 2 decimales")
        BigDecimal amount,

        // Opcional: si no se envía, es hoy. No puede ser futura (se valida en el service).
        LocalDate paidAt) {
}
