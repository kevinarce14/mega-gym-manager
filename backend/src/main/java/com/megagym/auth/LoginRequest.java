package com.megagym.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Usuario y contraseña para iniciar sesión. */
public record LoginRequest(

        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 50, message = "El usuario no puede tener más de 50 caracteres")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 72, message = "La contraseña no puede tener más de 72 caracteres")
        String password) {

    /** Sin la contraseña: que nunca aparezca en un log por accidente. */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
