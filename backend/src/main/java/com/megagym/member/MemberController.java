package com.megagym.member;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.megagym.fee.MemberStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;

/**
 * Endpoints de socios. El controller solo traduce HTTP <-> service:
 * no tiene lógica de negocio ni toca el repositorio.
 */
@RestController
@RequestMapping("/api/members")
@Tag(name = "Socios", description = "Alta, consulta, edición y baja de socios")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    @Operation(summary = "Registrar un socio",
            description = "Nombre, apellido, DNI y teléfono son obligatorios. El teléfono se acepta en formato "
                    + "local (11 3060-1712) y se guarda normalizado para WhatsApp (5491130601712).")
    @ApiResponse(responseCode = "201", description = "Socio creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "Ya existe un socio con ese DNI. Si está dado de baja, "
            + "la respuesta trae inactiveMemberId para poder reactivarlo")
    public ResponseEntity<MemberResponse> create(
            @Validated({Default.class, MemberRequest.OnCreate.class}) @RequestBody MemberRequest request) {
        MemberResponse created = memberService.create(request);
        // 201 Created + cabecera Location con la URL del nuevo socio (/api/members/{id})
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Listar y buscar socios",
            description = "Devuelve los socios activos ordenados por apellido y nombre. La búsqueda ignora tildes "
                    + "y mayúsculas, y acepta varias palabras en cualquier orden (\"juan perez\" o \"perez juan\"). "
                    + "Cada socio trae su estado, vencimiento y saldo. Los filtros se combinan entre sí.")
    @ApiResponse(responseCode = "200", description = "Lista de socios (vacía si no hay coincidencias)")
    public List<MemberSummary> list(
            @Parameter(description = "Nombre, apellido o DNI (completo o parcial)", example = "martin")
            @RequestParam(required = false) String search,
            @Parameter(description = "true = solo socios sin DNI cargado (registro incompleto)")
            @RequestParam(defaultValue = "false") boolean incomplete,
            @Parameter(description = "UP_TO_DATE = al día, DUE_SOON = por vencer, OVERDUE = vencido, INACTIVE = inactivo")
            @RequestParam(required = false) MemberStatus status,
            @Parameter(description = "true = solo socios con saldo pendiente")
            @RequestParam(defaultValue = "false") boolean withDebt) {
        return memberService.search(new MemberFilter(search, incomplete, status, withDebt));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver la ficha de un socio")
    @ApiResponse(responseCode = "200", description = "Datos del socio")
    @ApiResponse(responseCode = "404", description = "No existe o fue dado de baja")
    public MemberResponse get(@PathVariable Long id) {
        return memberService.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un socio",
            description = "Reemplaza todos los datos editables. Un campo opcional que no se envía queda vacío "
                    + "(salvo la fecha de alta, que se conserva). El DNI se puede agregar o corregir, pero no borrar. "
                    + "Si photoConsent pasa a false, se borra la foto del socio.")
    @ApiResponse(responseCode = "200", description = "Socio actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "No existe o fue dado de baja")
    @ApiResponse(responseCode = "409", description = "Otro socio ya tiene ese DNI")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberRequest request) {
        return memberService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Dar de baja un socio",
            description = "Baja lógica: el socio deja de aparecer, pero sus cuotas y pagos se conservan.")
    @ApiResponse(responseCode = "204", description = "Socio dado de baja")
    @ApiResponse(responseCode = "404", description = "No existe o ya fue dado de baja")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        memberService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactivar un socio dado de baja",
            description = "El socio vuelve a aparecer con sus datos y su historial de pagos. Si ya estaba activo, no cambia nada.")
    @ApiResponse(responseCode = "200", description = "Socio reactivado")
    @ApiResponse(responseCode = "404", description = "El socio no existe")
    public MemberResponse reactivate(@PathVariable Long id) {
        return memberService.reactivate(id);
    }
}
