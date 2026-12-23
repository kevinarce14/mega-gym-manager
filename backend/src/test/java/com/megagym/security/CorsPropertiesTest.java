package com.megagym.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class CorsPropertiesTest {

    @Test
    void limpiaEspaciosYValoresVacios() {
        var properties = new CorsProperties(Arrays.asList(" https://a.vercel.app ", "", "http://localhost:5173"));

        assertThat(properties.allowedOrigins()).containsExactly("https://a.vercel.app", "http://localhost:5173");
    }

    @Test
    void sinValorQuedaVacio() {
        assertThat(new CorsProperties(null).allowedOrigins()).isEmpty();
    }

    @Test
    void rechazaElComodin() {
        assertThatThrownBy(() -> new CorsProperties(List.of("*")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CORS_ALLOWED_ORIGINS");
    }
}
