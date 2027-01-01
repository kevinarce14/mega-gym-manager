package com.megagym.dashboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.megagym.user.Role;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Panel", description = "Resumen de la pantalla de inicio")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @Operation(summary = "Datos del panel de inicio",
            description = "Cantidad de socios por estado, con deuda y con registro incompleto, "
                    + "y los recordatorios para hoy. Para un empleado, los recordatorios vienen vacíos: los manda el dueño.")
    @ApiResponse(responseCode = "200", description = "Contadores y recordatorios")
    public DashboardResponse get(HttpServletRequest request) {
        return request.isUserInRole(Role.ADMIN.name())
                ? dashboardService.get()
                : dashboardService.getWithoutReminders();
    }
}
