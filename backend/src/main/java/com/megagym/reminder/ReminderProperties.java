package com.megagym.reminder;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Configuración de los recordatorios: bloque "megagym.reminders" de application.yml.
 * En la Etapa 8 las plantillas se van a poder editar desde la pantalla de Configuración.
 *
 * @param gymName          reemplaza a {gimnasio} en los mensajes
 * @param beforeDays       se sugiere avisar desde esta cantidad de días antes del vencimiento
 * @param overdueAfterDays si no pagó, se sugiere avisar desde esta cantidad de días después
 * @param overdueUntilDays y se deja de sugerir pasada esta cantidad de días
 */
@Validated
@ConfigurationProperties("megagym.reminders")
public record ReminderProperties(
        @NotBlank String gymName,
        @Min(1) int beforeDays,
        @Min(1) int overdueAfterDays,
        int overdueUntilDays,
        @NotNull @Valid Templates templates) {

    /** Un mensaje por tipo. Variables: {nombre}, {fecha}, {gimnasio} y {saldo}. */
    public record Templates(
            @NotBlank String before,
            @NotBlank String due,
            @NotBlank String overdue,
            @NotBlank String balance) {
    }

    @AssertTrue(message = "overdue-until-days no puede ser menor que overdue-after-days")
    boolean isOverdueRangeValid() {
        return overdueUntilDays >= overdueAfterDays;
    }
}
