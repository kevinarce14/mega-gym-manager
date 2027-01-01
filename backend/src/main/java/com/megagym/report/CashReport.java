package com.megagym.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.megagym.daypass.DayPassResponse;
import com.megagym.drink.DrinkSaleResponse;
import com.megagym.price.PaymentMethod;

import io.swagger.v3.oas.annotations.media.Schema;

/** Caja de un mes: lo cobrado por cuotas, por día y por bebidas según la fecha de cada pago, sin contar los anulados. */
public record CashReport(
        @Schema(type = "string", example = "2026-12")
        YearMonth month,
        BigDecimal total,
        long payments,
        @Schema(description = "Todos los medios de pago, aunque no tengan cobros")
        List<MethodTotal> byMethod,
        @Schema(description = "Socios que pagaron en el mes, uno por fila, en el orden en que pagaron")
        List<Payer> payers,
        @Schema(description = "Pagos por día, que no son de ningún socio. Ya están sumados en total y byMethod")
        DayPasses dayPasses,
        @Schema(description = "Venta de bebidas. Ya está sumada en total y byMethod")
        DrinkSales drinks) {

    public record DrinkSales(
            BigDecimal total,
            @Schema(description = "Unidades vendidas")
            int units,
            @Schema(description = "Cuánto se vendió de cada bebida, primero la que más se vendió")
            List<DrinkTotal> byDrink,
            @Schema(description = "Cada venta, primero las más nuevas")
            List<DrinkSaleResponse> items) {
    }

    public record DrinkTotal(String drinkName, int units, BigDecimal total) {

        public DrinkTotal plus(DrinkTotal other) {
            return new DrinkTotal(drinkName, units + other.units, total.add(other.total));
        }
    }

    public record DayPasses(BigDecimal total, List<DayPassResponse> items) {
    }

    public record MethodTotal(PaymentMethod paymentMethod, String paymentMethodLabel, BigDecimal total, long payments) {
    }

    public record Payer(
            Long memberId,
            String firstName,
            String lastName,
            @Schema(description = "false = hoy está dado de baja, así que no tiene ficha para abrir")
            boolean active,
            @Schema(description = "Fecha de su primer pago del mes")
            LocalDate paidAt,
            @Schema(description = "Medios de pago que usó, sin repetir", example = "[\"Efectivo\"]")
            List<String> paymentMethodLabels,
            @Schema(description = "Quiénes le cobraron, sin repetir. Vacía si es anterior a que se guardara este dato")
            List<String> registeredBy,
            @Schema(description = "Suma de sus pagos del mes")
            BigDecimal total,
            @Schema(description = "true = su fecha de alta es de ese mes")
            boolean joinedThisMonth,
            @Schema(description = "true = hoy debe un saldo, de cualquier mes")
            boolean hasDebt) {
    }
}
