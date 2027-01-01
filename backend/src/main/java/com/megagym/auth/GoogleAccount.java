package com.megagym.auth;

/**
 * Una cuenta de Google ya verificada.
 *
 * @param sub   id de la cuenta. A diferencia del email, nunca cambia ni se reutiliza
 * @param email en minúsculas
 */
public record GoogleAccount(String sub, String email) {
}
