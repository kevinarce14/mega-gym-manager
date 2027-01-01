package com.megagym.employee;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Solo para el dueño (ver SecurityConfig). */
@RestController
@RequestMapping("/api/employees")
@Tag(name = "Empleados", description = "Invitar, aprobar y quitar el acceso")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final InvitationService invitationService;

    public EmployeeController(EmployeeService employeeService, InvitationService invitationService) {
        this.employeeService = employeeService;
        this.invitationService = invitationService;
    }

    @GetMapping
    @Operation(summary = "Listar empleados", description = "Primero los que esperan aprobación. No incluye a los que ya no tienen acceso.")
    @ApiResponse(responseCode = "200", description = "Empleados")
    public List<EmployeeResponse> list() {
        return employeeService.list();
    }

    @PostMapping("/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Invitar a un empleado", description = "Devuelve el código del QR: sirve una sola vez y vence a los 15 minutos.")
    @ApiResponse(responseCode = "201", description = "Invitación creada")
    @ApiResponse(responseCode = "400", description = "Falta el nombre")
    public InvitationResponse invite(@Valid @RequestBody InvitationRequest request) {
        return invitationService.create(request);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Aprobar a un empleado", description = "Desde ese momento puede entrar con su cuenta de Google.")
    @ApiResponse(responseCode = "200", description = "Aprobado")
    @ApiResponse(responseCode = "400", description = "Ya no tiene acceso: hay que invitarlo de nuevo")
    @ApiResponse(responseCode = "404", description = "No existe ese empleado")
    public EmployeeResponse approve(@PathVariable Long id) {
        return employeeService.approve(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Rechazar o quitar el acceso",
            description = "Corta su sesión en el momento. Lo que registró se conserva con su nombre.")
    @ApiResponse(responseCode = "204", description = "Ya no tiene acceso")
    @ApiResponse(responseCode = "404", description = "No existe ese empleado")
    public void revoke(@PathVariable Long id) {
        employeeService.revoke(id);
    }
}
