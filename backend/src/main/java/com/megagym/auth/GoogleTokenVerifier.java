package com.megagym.auth;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.megagym.user.AppUser;

/**
 * Comprueba que un ID token lo haya emitido Google, para nuestra aplicación.
 *
 * El ID token también es un JWT, pero no se firma como los nuestros:
 * - Los nuestros usan HS256: una sola clave secreta firma y verifica.
 * - Los de Google usan RS256: Google firma con una clave privada y publica la otra mitad, la pública,
 *   que solo sirve para verificar. El decoder la descarga y la guarda en memoria.
 *
 * El decoder NO se registra como @Bean: Spring Security usa el único JwtDecoder que encuentra para las
 * sesiones, y con dos no sabría cuál elegir. Además, un token de Google nunca tiene que servir
 * directamente como sesión.
 */
@Component
public class GoogleTokenVerifier {

    private static final String KEYS_URL = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Duration KEYS_TIMEOUT = Duration.ofSeconds(5);

    /** Google documenta las dos formas. */
    private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final GoogleProperties properties;
    private final JwtDecoder decoder;

    // Con dos constructores, @Autowired le dice a Spring cuál usar.
    @Autowired
    public GoogleTokenVerifier(GoogleProperties properties) {
        this(properties, googleDecoder());
    }

    /** Para los tests: permite verificar con una clave propia en lugar de las de Google. */
    GoogleTokenVerifier(GoogleProperties properties, NimbusJwtDecoder decoder) {
        decoder.setJwtValidator(validator(properties.clientId()));
        this.properties = properties;
        this.decoder = decoder;
    }

    public GoogleAccount verify(String credential) {
        if (!properties.isConfigured()) {
            throw new GoogleLoginUnavailableException(
                    "El inicio con Google no está configurado. Entrá con tu usuario y contraseña.");
        }

        Jwt jwt;
        try {
            jwt = decoder.decode(credential);
        } catch (BadJwtException e) {
            throw new InvalidGoogleTokenException("ID token de Google rechazado: " + e.getMessage(), e);
        } catch (JwtException e) {
            // No es culpa del token: no se pudieron descargar las claves públicas.
            throw new GoogleLoginUnavailableException(
                    "No pudimos comunicarnos con Google. Probá de nuevo o entrá con tu usuario y contraseña.", e);
        }

        String sub = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        if (sub == null || sub.isBlank() || email == null || email.isBlank()) {
            throw new InvalidGoogleTokenException("El ID token de Google no trae la cuenta o el email.");
        }
        return new GoogleAccount(sub, AppUser.normalizeEmail(email));
    }

    /** La firma la verifica el decoder. Esto revisa el contenido: tienen que cumplirse todas las reglas. */
    private static OAuth2TokenValidator<Jwt> validator(String clientId) {
        return new DelegatingOAuth2TokenValidator<>(List.of(
                new JwtTimestampValidator(), // vencimiento
                new JwtClaimValidator<Object>("iss", issuer -> issuer != null && ISSUERS.contains(issuer.toString())),
                // "aud": para qué aplicación se emitió. Sin esto, otra web con inicio de Google podría
                // usar acá los tokens de sus propios usuarios.
                new JwtClaimValidator<List<String>>("aud", audience -> audience != null && audience.contains(clientId)),
                new JwtClaimValidator<Object>("email_verified",
                        verified -> verified != null && Boolean.parseBoolean(verified.toString()))));
    }

    private static NimbusJwtDecoder googleDecoder() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(KEYS_TIMEOUT);
        requestFactory.setReadTimeout(KEYS_TIMEOUT);
        return NimbusJwtDecoder.withJwkSetUri(KEYS_URL).restOperations(new RestTemplate(requestFactory)).build();
    }
}
