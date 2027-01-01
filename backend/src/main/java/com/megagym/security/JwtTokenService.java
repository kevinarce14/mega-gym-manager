package com.megagym.security;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Emite el JWT después de un login correcto.
 *
 * Un JWT tiene tres partes separadas por puntos: header.payload.firma.
 * - header: el algoritmo (HS256).
 * - payload ("claims"): quién es (sub), quién lo emitió (iss), cuándo (iat) y hasta cuándo vale (exp),
 *   más los roles. Está codificado en Base64, NO cifrado: cualquiera lo puede leer en jwt.io.
 *   Por eso nunca se pone información sensible.
 * - firma: HMAC del header y el payload con JWT_SECRET. Si alguien cambia un solo carácter del
 *   payload (por ejemplo, para alargar el vencimiento), la firma ya no coincide y el token se rechaza.
 */
@Service
public class JwtTokenService {

    /** Quién emite los tokens. SecurityConfig rechaza los que traen otro "iss". */
    public static final String ISSUER = "mega-gym";

    /**
     * Nombre del claim con los roles, sin el prefijo ROLE_: ["ADMIN"]. Es informativo: los permisos se
     * deciden con el rol que tiene el usuario en la base (ver ActiveUserConverter).
     */
    public static final String ROLES_CLAIM = "roles";

    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    public JwtTokenService(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public IssuedToken issue(Authentication authentication) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.ttl());

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(ROLES_CLAIM, roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    /** El token firmado y cuándo vence (el frontend lo usa para saber cuándo pedir login de nuevo). */
    public record IssuedToken(String value, Instant expiresAt) {
    }
}
