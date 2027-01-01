package com.megagym.fee;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

import io.swagger.v3.oas.annotations.media.Schema;

/** Un pago tal como lo devuelve la API, incluidos los anulados. */
public record PaymentResponse(
        Long id,
        LocalDate paidAt,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        String paymentMethodLabel,
        boolean voided,
        String voidReason,
        @Schema(description = "Quién lo registró; null si es anterior a que se guardara este dato")
        String registeredBy,
        Instant createdAt) {

    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getPaidAt(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentMethod().label(),
                payment.isVoided(),
                payment.getVoidReason(),
                payment.registeredBy(),
                payment.getCreatedAt());
    }
}
