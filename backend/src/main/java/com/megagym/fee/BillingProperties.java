package com.megagym.fee;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;

/**
 * Reglas configurables de las cuotas: bloque "megagym.billing" de application.yml.
 *
 * Los umbrales que cambia el dueño (días "por vencer", meses para "inactivo") están en la tabla settings.
 * Spring convierte el texto al enum (payment-date -> PAYMENT_DATE). Con @Validated, un valor inválido
 * impide que la aplicación arranque.
 *
 * @param lateFeeStart desde cuándo arranca la cuota de un socio que paga atrasado
 */
@Validated
@ConfigurationProperties("megagym.billing")
public record BillingProperties(
        @NotNull @DefaultValue("payment-date") LateFeeStart lateFeeStart) {
}
