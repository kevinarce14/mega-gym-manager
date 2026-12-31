package com.megagym.fee;

import java.math.BigDecimal;

import com.megagym.price.PaymentMethod;

/** Lo cobrado con un medio de pago. Es el resultado de PaymentRepository.totalsByMethod. */
public record PaymentMethodTotal(PaymentMethod paymentMethod, BigDecimal total, long payments) {

    public PaymentMethodTotal plus(PaymentMethodTotal other) {
        return new PaymentMethodTotal(paymentMethod, total.add(other.total), payments + other.payments);
    }
}
