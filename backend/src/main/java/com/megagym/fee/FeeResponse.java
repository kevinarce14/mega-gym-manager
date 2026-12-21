package com.megagym.fee;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.megagym.price.PaymentMethod;

/** Una cuota con sus pagos, tal como la devuelve la API. */
public record FeeResponse(
        Long id,
        Long memberId,
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal amountDue,
        BigDecimal paidAmount,
        BigDecimal balance,
        PaymentMethod paymentMethod,
        String paymentMethodLabel,
        FeeStatus status,
        List<PaymentResponse> payments,
        Instant createdAt) {

    static FeeResponse from(Fee fee) {
        return new FeeResponse(
                fee.getId(),
                fee.getMember().getId(),
                fee.getPeriodStart(),
                fee.getPeriodEnd(),
                fee.getAmountDue(),
                fee.paidAmount(),
                fee.balance(),
                fee.getPaymentMethod(),
                fee.getPaymentMethod().label(),
                fee.getStatus(),
                fee.getPayments().stream().map(PaymentResponse::from).toList(),
                fee.getCreatedAt());
    }
}
