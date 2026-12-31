package com.megagym.drink;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Datos para registrar una venta: una bebida de la lista (drinkId y quantity) o "Otra" (amount). */
public record DrinkSaleRequest(

        @NotNull(message = "El medio de pago es obligatorio")
        PaymentMethod paymentMethod,

        @Schema(description = "Bebida de la lista. Sin este dato la venta es \"Otra\" y hay que mandar amount")
        Long drinkId,

        @Schema(description = "Unidades de la bebida de la lista. Por defecto, 1")
        @Positive(message = "La cantidad tiene que ser mayor a cero")
        @Max(value = 50, message = "La cantidad no puede superar las 50 unidades")
        Integer quantity,

        @Schema(description = "Total cobrado. Solo para \"Otra\"")
        @Positive(message = "El monto tiene que ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El monto puede tener hasta 10 cifras y 2 decimales")
        BigDecimal amount,

        // Opcional: si no se envía, es hoy. No puede ser futura (se valida en el service).
        LocalDate soldAt) {
}
