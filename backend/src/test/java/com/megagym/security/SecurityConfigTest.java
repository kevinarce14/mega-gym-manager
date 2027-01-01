package com.megagym.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.megagym.price.PriceController;
import com.megagym.price.PriceService;

/**
 * La seguridad de la API con tokens reales: firma, vencimiento, emisor y respuestas 401.
 * Usa PriceController como una ruta protegida cualquiera.
 */
@WebMvcTest(PriceController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private JwtProperties properties;

    @MockitoBean
    private PriceService priceService;

    @BeforeEach
    void adminExists() {
        when(userDetailsService.loadUserByUsername("admin")).thenReturn(admin().build());
    }

    private static User.UserBuilder admin() {
        return User.withUsername("admin").password("hash").roles("ADMIN");
    }

    private static JwtClaimsSet.Builder validClaims() {
        Instant now = Instant.now();
        return JwtClaimsSet.builder()
                .issuer(JwtTokenService.ISSUER)
                .subject("admin")
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofHours(1)))
                .claim(JwtTokenService.ROLES_CLAIM, List.of("ADMIN"));
    }

    private static String sign(JwtEncoder encoder, JwtClaimsSet claims) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private MvcTestResult getPrices(String token) {
        return mvc.get().uri("/api/prices").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
    }

    @Test
    void sinTokenDevuelve401EnEspaniol() {
        var result = mvc.get().uri("/api/prices").exchange();

        assertThat(result).hasStatus(401).hasHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Sesión requerida");
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("Tenés que iniciar sesión para usar esta función.");
    }

    @Test
    void conUnTokenValidoDejaPasar() {
        when(priceService.currentPrices()).thenReturn(List.of());

        assertThat(getPrices(sign(encoder, validClaims().build()))).hasStatusOk();
    }

    @Test
    void elTokenDeUnUsuarioSinAccesoDevuelve401() {
        when(userDetailsService.loadUserByUsername("admin")).thenReturn(admin().disabled(true).build());

        var result = getPrices(sign(encoder, validClaims().build()));

        assertThat(result).hasStatus(401);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Sesión vencida");
    }

    @Test
    void elTokenDeUnUsuarioQueNoExisteDevuelve401() {
        when(userDetailsService.loadUserByUsername("admin")).thenThrow(new UsernameNotFoundException("No existe"));

        assertThat(getPrices(sign(encoder, validClaims().build()))).hasStatus(401);
    }

    @Test
    void unTokenVencidoDevuelve401() {
        Instant past = Instant.now().minus(Duration.ofHours(16));
        String token = sign(encoder, validClaims().issuedAt(past).expiresAt(past.plus(Duration.ofHours(15))).build());

        var result = getPrices(token);

        assertThat(result).hasStatus(401);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Sesión vencida");
    }

    @Test
    void unTokenFirmadoConOtraClaveDevuelve401() {
        // Alguien que no conoce JWT_SECRET arma un token con su propia clave.
        var otherKey = new SecretKeySpec("otra-clave-de-32-bytes-o-mas-para-firmar".getBytes(), "HmacSHA256");
        var forger = NimbusJwtEncoder.withSecretKey(otherKey).algorithm(MacAlgorithm.HS256).build();

        assertThat(getPrices(sign(forger, validClaims().build()))).hasStatus(401);
    }

    @Test
    void unTokenDeOtroEmisorDevuelve401() {
        assertThat(getPrices(sign(encoder, validClaims().issuer("otro-sistema").build()))).hasStatus(401);
    }

    @Test
    void unTokenMalFormadoDevuelve401() {
        assertThat(getPrices("esto-no-es-un-jwt")).hasStatus(401);
    }

    // ------------------------------------------------------------------------------- CORS

    /** La consulta "preflight" que manda el navegador antes de un POST desde otro dominio. */
    private MvcTestResult preflight(String origin) {
        return mvc.options().uri("/api/prices")
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange();
    }

    @Test
    void elPreflightDelFrontendSePermiteSinToken() {
        var result = preflight("http://localhost:5173");

        assertThat(result).hasStatusOk()
                .hasHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173");
        assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS))
                .containsIgnoringCase("authorization");
    }

    @Test
    void elPreflightDeOtroDominioSeRechaza() {
        var result = preflight("https://sitio-ajeno.com");

        assertThat(result).hasStatus(403).doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    @Test
    void laClaveSaleDeLaConfiguracionDeTest() {
        assertThat(properties.ttl()).isEqualTo(Duration.ofHours(15));
    }
}
