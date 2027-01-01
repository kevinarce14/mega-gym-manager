package com.megagym.employee;

import java.time.Instant;

/** Lo que ve el empleado al abrir el QR. */
public record InvitationPage(String employeeName, Instant expiresAt) {
}
