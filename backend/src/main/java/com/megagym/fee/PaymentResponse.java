package com.megagym.fee;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.megagym.price.PaymentMethod;

/** Un pago tal como lo devuelve la API, incluidos los anulados. */
public record PaymentResponse(
        Long id,
        LocalDate paidAt,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        String paymentMethodLabel,
        boolean voided,
        String voidReason,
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
                payment.getCreatedAt());
    }
}
