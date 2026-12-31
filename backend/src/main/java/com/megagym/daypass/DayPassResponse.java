package com.megagym.daypass;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Un pago por día tal como lo devuelve la API. */
public record DayPassResponse(
        Long id,
        LocalDate paidAt,
        BigDecimal amount,
        String paymentMethodLabel,
        boolean voided,
        String voidReason) {

    public static DayPassResponse from(DayPass dayPass) {
        return new DayPassResponse(dayPass.getId(), dayPass.getPaidAt(), dayPass.getAmount(),
                dayPass.getPaymentMethod().label(), dayPass.isVoided(), dayPass.getVoidReason());
    }
}
