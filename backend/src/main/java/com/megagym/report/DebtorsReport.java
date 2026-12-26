package com.megagym.report;

import java.math.BigDecimal;
import java.util.List;

import com.megagym.member.MemberSummary;

import io.swagger.v3.oas.annotations.media.Schema;

/** Socios activos con la cuota vencida o con saldo pendiente. */
public record DebtorsReport(
        @Schema(description = "Suma de los saldos pendientes")
        BigDecimal totalBalance,
        List<Debtor> debtors) {

    /** El monto que debe está en member.billing.balance. */
    public record Debtor(
            MemberSummary member,
            @Schema(description = "Días desde el vencimiento: 0 si la cuota está vigente, null si nunca pagó")
            Long daysOverdue) {
    }
}
