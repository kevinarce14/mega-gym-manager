package com.megagym.user;

import java.util.Arrays;

import org.springframework.security.core.Authentication;

/**
 * Rol de un usuario del sistema. Qué puede hacer cada uno se define en SecurityConfig.
 */
public enum Role {
    /** El dueño: puede todo. */
    ADMIN,
    /** Un empleado: registra pagos y socios. */
    EMPLOYEE;

    /**
     * Nombre de la "authority" en Spring Security. Por convención los roles llevan el prefijo
     * ROLE_: así funcionan hasRole("ADMIN") y @PreAuthorize("hasRole('ADMIN')").
     */
    public String authority() {
        return "ROLE_" + name();
    }

    /** El rol de un usuario ya autenticado. */
    public static Role of(Authentication authentication) {
        return Arrays.stream(values())
                .filter(role -> authentication.getAuthorities().stream()
                        .anyMatch(granted -> role.authority().equals(granted.getAuthority())))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("El usuario no tiene ningún rol."));
    }
}
