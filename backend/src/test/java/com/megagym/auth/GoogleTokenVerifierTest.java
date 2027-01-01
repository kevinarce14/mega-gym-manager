package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Firma tokens con una clave propia, como haría Google, y prueba cada regla. No usa internet. */
class GoogleTokenVerifierTest {

    private static final String CLIENT_ID = "mega-gym.apps.googleusercontent.com";

    private static KeyPair googleKeys;
    private static KeyPair otherKeys;

    @BeforeAll
    static void createKeys() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        googleKeys = generator.generateKeyPair();
        otherKeys = generator.generateKeyPair();
    }

    private static GoogleTokenVerifier verifier(String clientId) {
        return new GoogleTokenVerifier(new GoogleProperties(clientId),
                NimbusJwtDecoder.withPublicKey((RSAPublicKey) googleKeys.getPublic()).build());
    }

    /** Un token válido, con los cambios que pida cada test. */
    private static String token(KeyPair keys, Consumer<JwtClaimsSet.Builder> changes) {
        var claims = JwtClaimsSet.builder()
                .issuer("https://accounts.google.com")
                .audience(List.of(CLIENT_ID))
                .subject("1234567890")
                .issuedAt(Instant.now().minusSeconds(10))
                .expiresAt(Instant.now().plusSeconds(3600))
                .claim("email", "Duenio@Example.com")
                .claim("email_verified", true);
        changes.accept(claims);
        var encoder = NimbusJwtEncoder
                .withKeyPair((RSAPublicKey) keys.getPublic(), (RSAPrivateKey) keys.getPrivate()).build();
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS256).build(), claims.build())).getTokenValue();
    }

    private static void assertRejected(String token) {
        assertThatThrownBy(() -> verifier(CLIENT_ID).verify(token)).isInstanceOf(InvalidGoogleTokenException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = { "https://accounts.google.com", "accounts.google.com" })
    void aceptaUnTokenDeGoogleYNormalizaElEmail(String issuer) {
        var account = verifier(CLIENT_ID).verify(token(googleKeys, claims -> claims.claim("iss", issuer)));

        assertThat(account).isEqualTo(new GoogleAccount("1234567890", "duenio@example.com"));
    }

    @Test
    void rechazaUnTokenFirmadoPorOtro() {
        assertRejected(token(otherKeys, claims -> { }));
    }

    @Test
    void rechazaUnTokenDeOtraAplicacion() {
        assertRejected(token(googleKeys, claims -> claims.audience(List.of("otra.apps.googleusercontent.com"))));
    }

    @Test
    void rechazaUnTokenSinAplicacion() {
        assertRejected(token(googleKeys, claims -> claims.claims(all -> all.remove("aud"))));
    }

    @Test
    void rechazaOtroEmisor() {
        assertRejected(token(googleKeys, claims -> claims.issuer("https://accounts.example.com")));
    }

    @Test
    void rechazaUnTokenVencido() {
        assertRejected(token(googleKeys, claims -> claims
                .issuedAt(Instant.now().minusSeconds(7200))
                .expiresAt(Instant.now().minusSeconds(3600))));
    }

    @Test
    void rechazaUnEmailSinVerificar() {
        assertRejected(token(googleKeys, claims -> claims.claim("email_verified", false)));
        assertRejected(token(googleKeys, claims -> claims.claims(all -> all.remove("email_verified"))));
    }

    @Test
    void rechazaUnTokenSinEmail() {
        assertRejected(token(googleKeys, claims -> claims.claims(all -> all.remove("email"))));
    }

    @Test
    void rechazaCualquierOtroTexto() {
        assertRejected("esto-no-es-un-token");
    }

    @Test
    void sinClientIdElInicioConGoogleEstaApagado() {
        assertThatThrownBy(() -> verifier("").verify(token(googleKeys, claims -> { })))
                .isInstanceOf(GoogleLoginUnavailableException.class)
                .hasMessageContaining("no está configurado");
    }

    @Test
    void siNoSePuedenDescargarLasClavesAvisaQueGoogleNoResponde() {
        // Puerto 1: la conexión se rechaza en el momento.
        var verifier = new GoogleTokenVerifier(new GoogleProperties(CLIENT_ID),
                NimbusJwtDecoder.withJwkSetUri("http://localhost:1/certs").build());

        assertThatThrownBy(() -> verifier.verify(token(googleKeys, claims -> { })))
                .isInstanceOf(GoogleLoginUnavailableException.class)
                .hasCauseInstanceOf(JwtException.class);
    }
}
