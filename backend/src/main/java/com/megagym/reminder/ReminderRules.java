package com.megagym.reminder;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.megagym.settings.Settings;

/**
 * Cuándo corresponde cada recordatorio (sección 5.5 de CLAUDE.md).
 * Igual que BillingRules, solo hace cálculos: no consulta la base ni el reloj.
 */
@Component
public class ReminderRules {

    /**
     * Recordatorio de vencimiento que se puede mandar hoy, si hay alguno.
     *
     * El anticipado se habilita recién unos días antes: como es uno solo por cuota, mandarlo
     * con mucha anticipación dejaría al socio sin aviso cuando se acerca la fecha.
     */
    public Optional<ReminderType> availableFor(LocalDate dueDate, LocalDate today, Settings settings) {
        if (dueDate == null) {
            return Optional.empty(); // nunca pagó: no hay vencimiento para recordar
        }
        if (today.isEqual(dueDate)) {
            return Optional.of(ReminderType.DUE);
        }
        if (today.isAfter(dueDate)) {
            return Optional.of(ReminderType.OVERDUE);
        }
        boolean tooEarly = today.isBefore(dueDate.minusDays(settings.getReminderBeforeDays()));
        return tooEarly ? Optional.empty() : Optional.of(ReminderType.BEFORE);
    }

    /**
     * Recordatorio que conviene mandar hoy, si hay alguno. El de cuota vencida se puede mandar siempre,
     * pero solo se sugiere durante unos días.
     *
     * Son rangos de días y no días exactos: si el dueño no abre la app justo 3 días antes,
     * el aviso sigue apareciendo al día siguiente en lugar de perderse.
     */
    public Optional<ReminderType> suggestionFor(LocalDate dueDate, LocalDate today, Settings settings) {
        return availableFor(dueDate, today, settings)
                .filter(type -> type != ReminderType.OVERDUE
                        || !today.isBefore(dueDate.plusDays(settings.getReminderOverdueAfterDays()))
                                && !today.isAfter(dueDate.plusDays(settings.getReminderOverdueUntilDays())));
    }
}
