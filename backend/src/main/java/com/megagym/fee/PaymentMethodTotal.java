package com.megagym.fee;

import java.math.BigDecimal;

import com.megagym.price.PaymentMethod;

/** Resultado de PaymentRepository.totalsByMethod: lo cobrado con un medio de pago. */
public record PaymentMethodTotal(PaymentMethod paymentMethod, BigDecimal total, long payments) {
}
