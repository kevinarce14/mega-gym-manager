package com.megagym.price;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Un precio tal como lo devuelve la API. */
public record PriceResponse(
        Long id,
        PaymentMethod paymentMethod,
        String paymentMethodLabel,
        BigDecimal amount,
        LocalDate validFrom,
        Instant createdAt) {

    static PriceResponse from(Price price) {
        return new PriceResponse(
                price.getId(),
                price.getPaymentMethod(),
                price.getPaymentMethod().label(),
                price.getAmount(),
                price.getValidFrom(),
                price.getCreatedAt());
    }
}
