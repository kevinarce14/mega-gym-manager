package com.megagym.fee;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Reglas configurables de las cuotas: bloque "megagym.billing" de application.yml.
 *
 * Spring convierte los nombres y tipos solo (due-soon-days -> int dueSoonDays, payment-date -> enum).
 * Con @Validated, un valor inválido impide que la aplicación arranque.
 *
 * @param lateFeeStart        desde cuándo arranca la cuota de un socio que paga atrasado
 * @param dueSoonDays         "por vencer" si faltan esta cantidad de días o menos
 * @param inactiveAfterMonths "inactivo" si pasaron más de estos meses desde el vencimiento
 */
@Validated
@ConfigurationProperties("megagym.billing")
public record BillingProperties(
        @NotNull @DefaultValue("payment-date") LateFeeStart lateFeeStart,
        @Min(0) @DefaultValue("3") int dueSoonDays,
        @Min(1) @DefaultValue("2") int inactiveAfterMonths) {
}
