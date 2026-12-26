package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.megagym.reminder.ReminderRules.Suggestion;
import com.megagym.settings.TestSettings;

class ReminderRulesTest {

    private static final LocalDate DUE_DATE = LocalDate.of(2027, 3, 15);

    private final ReminderRules rules = new ReminderRules();

    @ParameterizedTest(name = "el {0} se sugiere {1}")
    @CsvSource({
            "2027-03-11, ,        ",
            "2027-03-12, BEFORE,  2027-03-12",
            "2027-03-14, BEFORE,  2027-03-12",
            "2027-03-15, DUE,     2027-03-15",
            "2027-03-16, ,        ",
            "2027-03-17, ,        ",
            "2027-03-18, OVERDUE, 2027-03-18",
            "2027-03-25, OVERDUE, 2027-03-18",
            "2027-03-26, ,        "})
    void sugiereSegunLosDiasQueFaltanOPasaron(LocalDate today, ReminderType type, LocalDate since) {
        Suggestion expected = type == null ? null : new Suggestion(type, since);

        assertThat(rules.suggestionFor(DUE_DATE, today, TestSettings.settings()).orElse(null)).isEqualTo(expected);
    }

    @Test
    void sinVencimientoNoSugiereNada() {
        assertThat(rules.suggestionFor(null, DUE_DATE, TestSettings.settings())).isEmpty();
    }
}
