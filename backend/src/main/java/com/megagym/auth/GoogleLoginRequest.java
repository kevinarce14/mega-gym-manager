package com.megagym.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Lo que manda el frontend después de tocar "Iniciar sesión con Google".
 *
 * @param credential el ID token que entrega Google (el campo tiene el mismo nombre que en su biblioteca)
 */
public record GoogleLoginRequest(

        @NotBlank(message = "Falta la credencial de Google")
        @Size(max = 4096, message = "La credencial de Google no es válida")
        String credential) {

    /** Sin la credencial: que nunca aparezca en un log por accidente. */
    @Override
    public String toString() {
        return "GoogleLoginRequest[]";
    }
}
