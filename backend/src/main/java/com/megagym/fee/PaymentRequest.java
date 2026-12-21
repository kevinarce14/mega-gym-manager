package com.megagym.fee;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Datos para pagar el saldo (todo o una parte) de una cuota parcial. */
public record PaymentRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto tiene que ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El monto puede tener hasta 10 cifras y 2 decimales")
        BigDecimal amount,

        // Opcional: si no se envía, es hoy. No puede ser futura (se valida en el service).
        LocalDate paidAt) {
}
