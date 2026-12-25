package com.megagym.reminder;

import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.megagym.common.Money;
import com.megagym.fee.MemberBilling;

/** Arma el texto de un recordatorio: elige la plantilla y completa sus variables. */
@Component
public class ReminderMessages {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReminderProperties properties;

    public ReminderMessages(ReminderProperties properties) {
        this.properties = properties;
    }

    public String textFor(ReminderType type, String firstName, MemberBilling billing) {
        String dueDate = billing.dueDate() == null ? "" : billing.dueDate().format(DATE);
        return templateOf(type)
                .replace("{gimnasio}", properties.gymName())
                .replace("{fecha}", dueDate)
                .replace("{saldo}", Money.format(billing.balance())) // ya incluye el signo $
                .replace("{nombre}", firstName);
    }

    private String templateOf(ReminderType type) {
        ReminderProperties.Templates templates = properties.templates();
        return switch (type) {
            case BEFORE -> templates.before();
            case DUE -> templates.due();
            case OVERDUE -> templates.overdue();
            case BALANCE -> templates.balance();
        };
    }
}
