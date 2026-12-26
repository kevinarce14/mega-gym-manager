package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.megagym.TestcontainersConfiguration;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberStatus;
import com.megagym.settings.SettingsRepository;

/** Los mensajes que carga la migración: que no quede ninguna variable sin completar. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ReminderMessagesTest {

    @Autowired
    private SettingsRepository settingsRepository;

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            BEFORE  | ¡Hola Ana! Te recordamos que tu cuota de MEGA GYM vence el 05/04/2027. ¡Te esperamos!
            DUE     | ¡Hola Ana! Hoy vence tu cuota de MEGA GYM. ¡Te esperamos!
            OVERDUE | ¡Hola Ana! Tu cuota de MEGA GYM venció el 05/04/2027. Cuando puedas, acercate a renovarla. ¡Te esperamos!
            BALANCE | ¡Hola Ana! Te recordamos que tenés un saldo pendiente de $35.000 en MEGA GYM.
            """)
    void completaLasPlantillas(ReminderType type, String expected) {
        MemberBilling billing = new MemberBilling(MemberStatus.DUE_SOON, "Por vencer",
                LocalDate.of(2027, 4, 5), new BigDecimal("35000.00"));

        assertThat(new ReminderMessages().textFor(type, "Ana", billing, settingsRepository.findAll().getFirst()))
                .isEqualTo(expected);
    }
}
