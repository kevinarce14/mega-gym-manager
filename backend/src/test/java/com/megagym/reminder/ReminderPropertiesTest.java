package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberStatus;

/** Las plantillas reales de application.yml: que se lean bien y que no quede ninguna variable sin completar. */
class ReminderPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(ReminderProperties.class)
    static class TestConfig {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(TestConfig.class);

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

        runner.run(context -> assertThat(new ReminderMessages(context.getBean(ReminderProperties.class))
                .textFor(type, "Ana", billing)).isEqualTo(expected));
    }

    @Test
    void unRangoInvertidoImpideArrancar() {
        runner.withPropertyValues("megagym.reminders.overdue-until-days=2")
                .run(context -> assertThat(context).hasFailed());
    }
}
