package com.megagym.user;

import java.util.Objects;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** El usuario de la sesión: lo que necesita Spring Security, más el id que tiene en nuestra base. */
public class AuthenticatedUser extends User {

    private final Long id;

    AuthenticatedUser(AppUser user) {
        // Los tres true: la cuenta, la contraseña y el bloqueo no vencen en este sistema.
        // Sin contraseña va un texto vacío, que no coincide con ninguna: BCrypt siempre lo rechaza.
        super(user.getUsername(), Objects.requireNonNullElse(user.getPasswordHash(), ""), user.isActive(), true, true, true,
                AuthorityUtils.createAuthorityList(user.getRole().authority()));
        this.id = user.getId();
    }

    public Long getId() {
        return id;
    }
}
