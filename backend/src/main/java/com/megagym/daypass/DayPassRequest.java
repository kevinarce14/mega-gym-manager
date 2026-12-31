package com.megagym.daypass;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Datos para registrar un pago por día. */
public record DayPassRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        // Opcional: si no se envía, es el precio por día vigente.
        @Positive(message = "El monto tiene que ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El monto puede tener hasta 10 cifras y 2 decimales")
        BigDecimal amount,

        // Opcional: si no se envía, es hoy. No puede ser futura (se valida en el service).
        LocalDate paidAt) {
}
