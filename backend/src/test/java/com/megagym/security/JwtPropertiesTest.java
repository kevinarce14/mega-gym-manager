package com.megagym.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

/** Las validaciones que impiden arrancar con una clave débil o mal cargada. */
class JwtPropertiesTest {

    private static String base64OfLength(int bytes) {
        return Base64.getEncoder().encodeToString(new byte[bytes]);
    }

    @Test
    void aceptaUnaClaveDe32Bytes() {
        var properties = new JwtProperties(base64OfLength(32), Duration.ofHours(15));

        assertThat(properties.secretKey().getEncoded()).hasSize(32);
        assertThat(properties.secretKey().getAlgorithm()).isEqualTo("HmacSHA256");
    }

    @Test
    void sinClaveNoArranca() {
        assertThatThrownBy(() -> new JwtProperties("", Duration.ofHours(15)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Falta la variable de entorno JWT_SECRET");
        assertThatThrownBy(() -> new JwtProperties(null, Duration.ofHours(15)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unaClaveCortaNoArranca() {
        assertThatThrownBy(() -> new JwtProperties(base64OfLength(31), Duration.ofHours(15)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("al menos 32 bytes");
    }

    @Test
    void unaClaveQueNoEsBase64NoArranca() {
        assertThatThrownBy(() -> new JwtProperties("esto no es base64 !!!", Duration.ofHours(15)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Base64");
    }

    @Test
    void unaDuracionNoPositivaNoArranca() {
        assertThatThrownBy(() -> new JwtProperties(base64OfLength(32), Duration.ZERO))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("JWT_TTL");
    }
}
