package com.megagym.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            55000.00   | $55.000
            55000      | $55.000
            1234567.5  | $1.234.567,50
            0          | $0
            """)
    void formatoArgentino(BigDecimal amount, String expected) {
        assertThat(Money.format(amount)).isEqualTo(expected);
    }
}
