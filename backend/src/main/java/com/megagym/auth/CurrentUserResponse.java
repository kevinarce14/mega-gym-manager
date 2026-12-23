package com.megagym.auth;

import java.util.List;

/** El usuario de la sesión actual (GET /api/auth/me). */
public record CurrentUserResponse(String username, List<String> roles) {
}
