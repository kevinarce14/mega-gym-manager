package com.megagym.security;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración del JWT: bloque "megagym.security.jwt" de application.yml
 * (variables de entorno JWT_SECRET y JWT_TTL).
 *
 * El constructor compacto del record valida los valores: si la clave falta o es débil, la aplicación
 * NO arranca. Una API con una clave débil se puede falsificar, así que es mejor fallar en el deploy.
 *
 * @param secret clave para firmar los tokens, en Base64. Mínimo 32 bytes (256 bits), lo que exige HS256.
 * @param ttl    cuánto dura una sesión. Spring convierte "15h", "30m" o "7d" en un Duration.
 */
@ConfigurationProperties("megagym.security.jwt")
public record JwtProperties(String secret, @DefaultValue("15h") Duration ttl) {

    static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno JWT_SECRET (clave para firmar las sesiones).");
        }
        if (decode(secret).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET es muy corta: tiene que tener al menos " + MIN_SECRET_BYTES + " bytes (256 bits).");
        }
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalStateException("JWT_TTL tiene que ser una duración positiva, por ejemplo 15h.");
        }
    }

    /** La clave como objeto de Java, lista para firmar y verificar con HMAC-SHA256. */
    public SecretKey secretKey() {
        return new SecretKeySpec(decode(secret), "HmacSHA256");
    }

    private static byte[] decode(String secret) {
        try {
            return Base64.getDecoder().decode(secret.strip());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("JWT_SECRET tiene que estar codificada en Base64.", e);
        }
    }
}
