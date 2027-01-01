package com.megagym.daypass;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/** Un pago por día tal como lo devuelve la API. */
public record DayPassResponse(
        Long id,
        LocalDate paidAt,
        BigDecimal amount,
        String paymentMethodLabel,
        boolean voided,
        String voidReason,
        @Schema(description = "Quién lo registró; null si es anterior a que se guardara este dato")
        String registeredBy) {

    public static DayPassResponse from(DayPass dayPass) {
        return new DayPassResponse(dayPass.getId(), dayPass.getPaidAt(), dayPass.getAmount(),
                dayPass.getPaymentMethod().label(), dayPass.isVoided(), dayPass.getVoidReason(), dayPass.registeredBy());
    }
}
