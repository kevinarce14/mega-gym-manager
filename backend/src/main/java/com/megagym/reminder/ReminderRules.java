package com.megagym.reminder;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Component;

/**
 * Cuándo corresponde cada recordatorio (sección 5.5 de CLAUDE.md).
 * Igual que BillingRules, solo hace cálculos: no consulta la base ni el reloj.
 */
@Component
public class ReminderRules {

    /** Recordatorio sugerido y el día desde el que se sugiere. */
    public record Suggestion(ReminderType type, LocalDate since) {
    }

    private final ReminderProperties properties;

    public ReminderRules(ReminderProperties properties) {
        this.properties = properties;
    }

    /**
     * Recordatorio que conviene mandar hoy, si hay alguno.
     *
     * Son rangos de días y no días exactos: si el dueño no abre la app justo 3 días antes,
     * el aviso sigue apareciendo al día siguiente en lugar de perderse.
     */
    public Optional<Suggestion> suggestionFor(LocalDate dueDate, LocalDate today) {
        if (dueDate == null) {
            return Optional.empty(); // nunca pagó: no hay vencimiento para recordar
        }
        ReminderType type = typeFor(dueDate, today);
        LocalDate since = switch (type) {
            case BEFORE -> dueDate.minusDays(properties.beforeDays());
            case OVERDUE -> dueDate.plusDays(properties.overdueAfterDays());
            default -> dueDate;
        };
        boolean tooEarly = today.isBefore(since);
        boolean tooLate = today.isAfter(dueDate.plusDays(properties.overdueUntilDays()));
        return tooEarly || tooLate ? Optional.empty() : Optional.of(new Suggestion(type, since));
    }

    /** Mensaje que corresponde a un vencimiento, se sugiera o no mandarlo hoy. */
    public ReminderType typeFor(LocalDate dueDate, LocalDate today) {
        if (today.isBefore(dueDate)) {
            return ReminderType.BEFORE;
        }
        return today.isEqual(dueDate) ? ReminderType.DUE : ReminderType.OVERDUE;
    }
}
