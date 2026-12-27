package com.megagym.health;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.megagym.health.HealthResponse.Status;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;

/**
 * Endpoint de prueba: indica si la API está levantada y si llega a la base de datos.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    @SecurityRequirements // público
    public ResponseEntity<HealthResponse> health() {
        HealthResponse response = healthService.check();
        HttpStatus httpStatus = response.status() == Status.UP ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(httpStatus).body(response);
    }

    /**
     * Render lo consulta todo el tiempo para saber si la app está viva. No toca la base a propósito:
     * con cada consulta, Neon seguiría encendida y gastaría las horas del plan gratis.
     */
    @GetMapping("/live")
    @SecurityRequirements // público
    public ResponseEntity<Void> live() {
        return ResponseEntity.noContent().build();
    }
}
