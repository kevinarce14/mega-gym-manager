package com.megagym.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión con usuario y contraseña o con Google")
public class AuthController {

    private final AuthService authService;
    private final GoogleLoginService googleLoginService;

    public AuthController(AuthService authService, GoogleLoginService googleLoginService) {
        this.authService = authService;
        this.googleLoginService = googleLoginService;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión",
            description = "Devuelve un JWT. Mandalo en las demás requests con el header "
                    + "\"Authorization: Bearer <token>\". La sesión vence a las 15 horas (configurable con JWT_TTL).")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada")
    @ApiResponse(responseCode = "400", description = "Faltan el usuario o la contraseña")
    @ApiResponse(responseCode = "401", description = "Usuario o contraseña incorrectos")
    @ApiResponse(responseCode = "429", description = "Usuario bloqueado por demasiados intentos fallidos")
    @SecurityRequirements // sin candado en Swagger: es público
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/google")
    @Operation(summary = "Iniciar sesión con Google",
            description = "Recibe el ID token que Google le entrega al frontend y devuelve el mismo JWT que el login "
                    + "con contraseña. Solo entran las cuentas registradas en el sistema.")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada")
    @ApiResponse(responseCode = "400", description = "Falta la credencial de Google")
    @ApiResponse(responseCode = "401", description = "La credencial es falsa, está vencida o es de otra aplicación")
    @ApiResponse(responseCode = "403", description = "La cuenta de Google no está habilitada")
    @ApiResponse(responseCode = "503", description = "El inicio con Google no está configurado o Google no responde")
    @SecurityRequirements // sin candado en Swagger: es público
    public LoginResponse loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        return googleLoginService.login(request);
    }

    /**
     * Spring inyecta el Authentication de la request actual: el usuario que armó el filtro del JWT.
     * Es como el @Req() req.user de NestJS con Passport.
     */
    @GetMapping("/me")
    @Operation(summary = "Usuario actual",
            description = "Devuelve el usuario de la sesión. El frontend lo usa al abrir la app para saber si el token sigue vigente.")
    @ApiResponse(responseCode = "200", description = "Sesión vigente")
    @ApiResponse(responseCode = "401", description = "Sin sesión o sesión vencida")
    public CurrentUserResponse me(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .toList();
        return new CurrentUserResponse(authentication.getName(), roles);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar la contraseña",
            description = "Cambia la contraseña del usuario de la sesión. Pide la actual para confirmar.")
    @ApiResponse(responseCode = "204", description = "Contraseña cambiada")
    @ApiResponse(responseCode = "400", description = "La contraseña actual no es correcta, o la nueva no es válida")
    public void changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authentication.getName(), request);
    }
}
