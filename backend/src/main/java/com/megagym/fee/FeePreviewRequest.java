package com.megagym.fee;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.megagym.price.PaymentMethod;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Parámetros de la URL para calcular una cuota antes de registrarla. Mismas reglas que FeeRequest. */
public record FeePreviewRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        // Opcional: si no se envía, es 1
        @Min(value = 1, message = "La cantidad de meses tiene que ser al menos 1")
        @Max(value = 12, message = "Se pueden pagar hasta 12 meses juntos")
        Integer months,

        // Opcional: si no se envía, es hoy
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate paidAt) {
}
