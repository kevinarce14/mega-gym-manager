package com.megagym.report;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import com.megagym.price.PaymentMethod;

import io.swagger.v3.oas.annotations.media.Schema;

/** Caja de un mes: lo cobrado según la fecha de cada pago, sin contar los anulados. */
public record CashReport(
        @Schema(type = "string", example = "2026-12")
        YearMonth month,
        BigDecimal total,
        long payments,
        @Schema(description = "Todos los medios de pago, aunque no tengan cobros")
        List<MethodTotal> byMethod) {

    public record MethodTotal(PaymentMethod paymentMethod, String paymentMethodLabel, BigDecimal total, long payments) {
    }
}
