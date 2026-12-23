package com.megagym.user;

/**
 * Rol de un usuario del sistema. En el MVP solo existe el dueño.
 * A futuro: EMPLOYEE (empleados con permisos reducidos).
 */
public enum Role {
    ADMIN;

    /**
     * Nombre de la "authority" en Spring Security. Por convención los roles llevan el prefijo
     * ROLE_: así funcionan hasRole("ADMIN") y @PreAuthorize("hasRole('ADMIN')").
     */
    public String authority() {
        return "ROLE_" + name();
    }
}
