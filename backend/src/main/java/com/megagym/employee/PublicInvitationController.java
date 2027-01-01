package com.megagym.employee;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.megagym.auth.GoogleAccount;
import com.megagym.auth.GoogleLoginRequest;
import com.megagym.auth.GoogleTokenVerifier;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Lo que usa el empleado desde su teléfono, SIN login (ver SecurityConfig). El código del QR es la llave. */
@RestController
@RequestMapping("/api/public/invitations/{token}")
@Tag(name = "Empleados")
@SecurityRequirements // en Swagger, sin candado
public class PublicInvitationController {

    private final InvitationService invitationService;
    private final GoogleTokenVerifier googleTokenVerifier;

    public PublicInvitationController(InvitationService invitationService, GoogleTokenVerifier googleTokenVerifier) {
        this.invitationService = invitationService;
        this.googleTokenVerifier = googleTokenVerifier;
    }

    @GetMapping
    @Operation(summary = "Abrir la invitación del QR")
    @ApiResponse(responseCode = "200", description = "A quién está dirigida")
    @ApiResponse(responseCode = "404", description = "El código no existe, venció o ya se usó")
    public InvitationPage open(@PathVariable String token) {
        return invitationService.open(token);
    }

    @PostMapping
    @Operation(summary = "Aceptar la invitación con Google",
            description = "Registra la cuenta como pendiente. No inicia sesión: primero la tiene que aprobar el dueño.")
    @ApiResponse(responseCode = "200", description = "Registrado, a la espera de aprobación")
    @ApiResponse(responseCode = "401", description = "La credencial de Google no es válida")
    @ApiResponse(responseCode = "404", description = "El código no existe, venció o ya se usó")
    @ApiResponse(responseCode = "409", description = "Esa cuenta de Google ya está registrada")
    public EmployeeResponse accept(@PathVariable String token, @Valid @RequestBody GoogleLoginRequest request) {
        // Primero Google y después la base: si Google tarda, no queda la invitación bloqueada mientras tanto.
        GoogleAccount account = googleTokenVerifier.verify(request.credential());
        return invitationService.accept(token, account);
    }
}
