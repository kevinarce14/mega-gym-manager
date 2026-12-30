package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.megagym.settings.TestSettings;

class ReminderRulesTest {

    private static final LocalDate DUE_DATE = LocalDate.of(2027, 3, 15);

    private final ReminderRules rules = new ReminderRules();

    @ParameterizedTest(name = "el {0} se sugiere {1}")
    @CsvSource({
            "2027-03-11, ",
            "2027-03-12, BEFORE",
            "2027-03-14, BEFORE",
            "2027-03-15, DUE",
            "2027-03-16, ",
            "2027-03-17, ",
            "2027-03-18, OVERDUE",
            "2027-03-25, OVERDUE",
            "2027-03-26, "})
    void sugiereSegunLosDiasQueFaltanOPasaron(LocalDate today, ReminderType type) {
        assertThat(rules.suggestionFor(DUE_DATE, today, TestSettings.settings()).orElse(null)).isEqualTo(type);
    }

    @ParameterizedTest(name = "el {0} se puede enviar {1}")
    @CsvSource({
            "2027-03-11, ",
            "2027-03-12, BEFORE",
            "2027-03-15, DUE",
            "2027-03-16, OVERDUE",
            "2027-05-30, OVERDUE"})
    void elAnticipadoSeHabilitaUnosDiasAntesYElDeVencidaNoCaduca(LocalDate today, ReminderType type) {
        assertThat(rules.availableFor(DUE_DATE, today, TestSettings.settings()).orElse(null)).isEqualTo(type);
    }

    @Test
    void sinVencimientoNoSugiereNada() {
        assertThat(rules.suggestionFor(null, DUE_DATE, TestSettings.settings())).isEmpty();
    }
}
