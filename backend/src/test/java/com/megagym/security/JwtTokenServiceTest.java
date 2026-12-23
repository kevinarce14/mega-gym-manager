package com.megagym.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Test unitario: emite un token y lo vuelve a leer con el mismo decoder que usa la aplicación. */
class JwtTokenServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("una-clave-de-prueba-de-al-menos-32-bytes".getBytes());

    @Test
    void emiteUnTokenConUsuarioRolesYVencimiento() {
        Instant now = Instant.now();
        var properties = new JwtProperties(SECRET, Duration.ofHours(15));
        var config = new SecurityConfig();
        var service = new JwtTokenService(config.jwtEncoder(properties), properties, Clock.fixed(now, ZoneOffset.UTC));
        var authentication = UsernamePasswordAuthenticationToken.authenticated("admin", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        var issued = service.issue(authentication);
        Jwt jwt = config.jwtDecoder(properties).decode(issued.value());

        assertThat(jwt.getSubject()).isEqualTo("admin");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtTokenService.ISSUER);
        assertThat(jwt.getClaimAsStringList(JwtTokenService.ROLES_CLAIM)).containsExactly("ADMIN");
        // JWT guarda las fechas en segundos: se comparan sin milisegundos.
        Instant expected = now.plus(Duration.ofHours(15)).truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        assertThat(jwt.getExpiresAt()).isEqualTo(expected);
        assertThat(issued.expiresAt()).isEqualTo(now.plus(Duration.ofHours(15)));
    }
}
