package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

/** Levanta un contexto mínimo (sin web ni base) para probar cómo se lee la configuración. */
class BillingPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(BillingProperties.class)
    static class TestConfig {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(TestConfig.class);

    @Test
    void leeLosValoresDeApplicationYml() {
        runner.withInitializer(new ConfigDataApplicationContextInitializer())
                .run(context -> assertThat(context.getBean(BillingProperties.class))
                        .isEqualTo(new BillingProperties(LateFeeStart.PAYMENT_DATE)));
    }

    @Test
    void convierteElTextoAlEnum() {
        runner.withPropertyValues("megagym.billing.late-fee-start=previous-due-date")
                .run(context -> assertThat(context.getBean(BillingProperties.class).lateFeeStart())
                        .isEqualTo(LateFeeStart.PREVIOUS_DUE_DATE));
    }

    @Test
    void unValorInvalidoImpideArrancar() {
        runner.withPropertyValues("megagym.billing.late-fee-start=cualquiera")
                .run(context -> assertThat(context).hasFailed());
    }
}
