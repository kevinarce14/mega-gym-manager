package com.megagym.user;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** El usuario de la sesión: lo que necesita Spring Security, más el id que tiene en nuestra base. */
public class AuthenticatedUser extends User {

    private final Long id;

    AuthenticatedUser(AppUser user) {
        // Los tres true: la cuenta, la contraseña y el bloqueo no vencen en este sistema.
        super(user.getUsername(), user.getPasswordHash(), user.isActive(), true, true, true,
                AuthorityUtils.createAuthorityList(user.getRole().authority()));
        this.id = user.getId();
    }

    public Long getId() {
        return id;
    }
}
