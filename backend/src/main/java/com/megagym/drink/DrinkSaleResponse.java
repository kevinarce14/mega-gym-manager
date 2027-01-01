package com.megagym.drink;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/** Una venta tal como la devuelve la API. */
public record DrinkSaleResponse(
        Long id,
        LocalDate soldAt,
        String drinkName,
        int quantity,
        BigDecimal amount,
        String paymentMethodLabel,
        boolean voided,
        String voidReason,
        @Schema(description = "Quién lo registró; null si es anterior a que se guardara este dato")
        String registeredBy) {

    public static DrinkSaleResponse from(DrinkSale sale) {
        return new DrinkSaleResponse(sale.getId(), sale.getSoldAt(), sale.getDrinkName(), sale.getQuantity(),
                sale.getAmount(), sale.getPaymentMethod().label(), sale.isVoided(), sale.getVoidReason(),
                sale.registeredBy());
    }
}
