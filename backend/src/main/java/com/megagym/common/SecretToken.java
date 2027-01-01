package com.megagym.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Código secreto de un enlace o un QR: 256 bits al azar, imposible de adivinar probando. */
public final class SecretToken {

    private static final SecureRandom RANDOM = new SecureRandom(); // no Random: ese se puede predecir
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private SecretToken() {
    }

    public static String generate() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static boolean isWellFormed(String token) {
        return FORMAT.matcher(token).matches();
    }

    /** SHA-256 alcanza: BCrypt es lento a propósito para contraseñas, que son cortas y se pueden adivinar. */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Java siempre incluye SHA-256", e);
        }
    }
}
