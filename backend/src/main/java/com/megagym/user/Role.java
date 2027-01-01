package com.megagym.user;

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
}
