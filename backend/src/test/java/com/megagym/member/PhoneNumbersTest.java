package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.megagym.common.exception.BusinessRuleException;

class PhoneNumbersTest {

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            11 3060-1712            | 5491130601712
            1130601712              | 5491130601712
            011 3060-1712           | 5491130601712
            11 15 3060-1712         | 5491130601712
            011 15 3060-1712        | 5491130601712
            (011) 15-3060-1712      | 5491130601712
            +54 9 11 3060-1712      | 5491130601712
            +54 11 3060-1712        | 5491130601712
            +54 9 11 15 3060-1712   | 5491130601712
            5491130601712           | 5491130601712
            3060-1712               | 5491130601712
            15 3060-1712            | 5491130601712
            0221 15 456-7890        | 5492214567890
            221 456-7890            | 5492214567890
            0341 15 555-1234        | 5493415551234
            02966 15 12-3456        | 5492966123456
            2966 123456             | 5492966123456
            """)
    void normalizaFormatosArgentinos(String input, String expected) {
        assertThat(PhoneNumbers.normalize(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "123", "abc", "11 3060-17", "11 3060-17123456", "011 16 3060-1712"})
    void rechazaTelefonosInvalidos(String input) {
        assertThatThrownBy(() -> PhoneNumbers.normalize(input))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("no es válido");
    }
}
