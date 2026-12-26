package com.megagym.settings;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Configuración que se lee y se guarda completa: el mismo DTO sirve para el GET y para el PUT. */
public record SettingsData(
        @Schema(description = "Reemplaza a {gimnasio} en los mensajes", example = "MEGA GYM")
        @NotBlank(message = "El nombre del gimnasio es obligatorio")
        @Size(max = 80, message = "El nombre puede tener hasta 80 caracteres")
        String gymName,

        @Schema(description = "\"Por vencer\" si faltan estos días o menos", example = "3")
        @NotNull(message = REQUIRED) @Min(value = 0, message = MIN) @Max(value = 15, message = MAX)
        Integer dueSoonDays,

        @Schema(description = "\"Inactivo\" si la cuota venció hace más de estos meses", example = "2")
        @NotNull(message = REQUIRED) @Min(value = 1, message = MIN) @Max(value = 24, message = MAX)
        Integer inactiveAfterMonths,

        @Schema(description = "Se sugiere avisar desde estos días antes del vencimiento", example = "3")
        @NotNull(message = REQUIRED) @Min(value = 1, message = MIN) @Max(value = 15, message = MAX)
        Integer reminderBeforeDays,

        @Schema(description = "Si no pagó, se sugiere avisar desde estos días después del vencimiento", example = "3")
        @NotNull(message = REQUIRED) @Min(value = 1, message = MIN) @Max(value = 60, message = MAX)
        Integer reminderOverdueAfterDays,

        @Schema(description = "Y se deja de sugerir pasados estos días", example = "10")
        @NotNull(message = REQUIRED) @Min(value = 1, message = MIN) @Max(value = 60, message = MAX)
        Integer reminderOverdueUntilDays,

        @Schema(description = "Mensaje antes del vencimiento")
        @NotBlank(message = REQUIRED_MESSAGE) @Size(max = 500, message = LONG_MESSAGE)
        @Pattern(regexp = KNOWN_VARIABLES, message = UNKNOWN_VARIABLE)
        String beforeMessage,

        @Schema(description = "Mensaje del día del vencimiento")
        @NotBlank(message = REQUIRED_MESSAGE) @Size(max = 500, message = LONG_MESSAGE)
        @Pattern(regexp = KNOWN_VARIABLES, message = UNKNOWN_VARIABLE)
        String dueMessage,

        @Schema(description = "Mensaje de cuota vencida")
        @NotBlank(message = REQUIRED_MESSAGE) @Size(max = 500, message = LONG_MESSAGE)
        @Pattern(regexp = KNOWN_VARIABLES, message = UNKNOWN_VARIABLE)
        String overdueMessage,

        @Schema(description = "Mensaje de saldo pendiente")
        @NotBlank(message = REQUIRED_MESSAGE) @Size(max = 500, message = LONG_MESSAGE)
        @Pattern(regexp = KNOWN_VARIABLES, message = UNKNOWN_VARIABLE)
        String balanceMessage) {

    private static final String REQUIRED = "Este valor es obligatorio";
    private static final String REQUIRED_MESSAGE = "El mensaje no puede quedar vacío";
    private static final String LONG_MESSAGE = "El mensaje puede tener hasta 500 caracteres";

    // {value} lo completa Bean Validation con el límite de la anotación.
    private static final String MIN = "Tiene que ser {value} o más";
    private static final String MAX = "Tiene que ser {value} o menos";

    /** Solo admite llaves alrededor de una variable conocida: ataja "{nombr}" o una llave sin cerrar. */
    private static final String KNOWN_VARIABLES = "[^{}]*(\\{(nombre|fecha|gimnasio|saldo)\\}[^{}]*)*";

    // Las llaves van escapadas (\\{) porque en estos textos Bean Validation también las usa para sus variables.
    private static final String UNKNOWN_VARIABLE =
            "Revisá las llaves: solo se pueden usar \\{nombre\\}, \\{fecha\\}, \\{gimnasio\\} y \\{saldo\\}";

    static SettingsData from(Settings settings) {
        return new SettingsData(
                settings.getGymName(),
                settings.getDueSoonDays(),
                settings.getInactiveAfterMonths(),
                settings.getReminderBeforeDays(),
                settings.getReminderOverdueAfterDays(),
                settings.getReminderOverdueUntilDays(),
                settings.getBeforeMessage(),
                settings.getDueMessage(),
                settings.getOverdueMessage(),
                settings.getBalanceMessage());
    }
}
