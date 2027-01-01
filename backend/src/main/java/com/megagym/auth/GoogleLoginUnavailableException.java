package com.megagym.auth;

/** No se puede usar el inicio con Google: falta configurarlo o Google no responde. Responde 503. */
public class GoogleLoginUnavailableException extends RuntimeException {

    public GoogleLoginUnavailableException(String message) {
        super(message);
    }

    public GoogleLoginUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
