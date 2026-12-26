package com.megagym.reminder;

import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.megagym.common.Money;
import com.megagym.fee.MemberBilling;
import com.megagym.settings.Settings;

/** Arma el texto de un recordatorio: elige la plantilla y completa sus variables. */
@Component
public class ReminderMessages {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String textFor(ReminderType type, String firstName, MemberBilling billing, Settings settings) {
        String dueDate = billing.dueDate() == null ? "" : billing.dueDate().format(DATE);
        return templateOf(type, settings)
                .replace("{gimnasio}", settings.getGymName())
                .replace("{fecha}", dueDate)
                .replace("${saldo}", "{saldo}") // el monto ya trae el signo $: que no salga "$$35.000"
                .replace("{saldo}", Money.format(billing.balance()))
                .replace("{nombre}", firstName);
    }

    private String templateOf(ReminderType type, Settings settings) {
        return switch (type) {
            case BEFORE -> settings.getBeforeMessage();
            case DUE -> settings.getDueMessage();
            case OVERDUE -> settings.getOverdueMessage();
            case BALANCE -> settings.getBalanceMessage();
        };
    }
}
