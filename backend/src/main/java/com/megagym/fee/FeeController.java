package com.megagym.fee;

import java.net.URI;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de cuotas y pagos. Las rutas empiezan distinto (/members, /fees, /payments) porque cada
 * operación parte de un recurso diferente, pero todas usan el mismo service.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Cuotas y pagos", description = "Registro de cuotas, pago de saldos y anulaciones")
public class FeeController {

    private final FeeService feeService;

    public FeeController(FeeService feeService) {
        this.feeService = feeService;
    }

    @GetMapping("/members/{memberId}/fees")
    @Operation(summary = "Historial de cuotas de un socio",
            description = "De la más nueva a la más vieja, con sus pagos. Incluye las cuotas y los pagos anulados.")
    @ApiResponse(responseCode = "200", description = "Cuotas del socio (vacía si nunca pagó)")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public List<FeeResponse> history(@PathVariable Long memberId) {
        return feeService.history(memberId);
    }

    /**
     * Sin @RequestBody, Spring arma el record con los parámetros de la URL (como @Query() con un DTO en
     * NestJS). @ParameterObject hace que Swagger los muestre por separado.
     */
    @GetMapping("/members/{memberId}/fees/preview")
    @Operation(summary = "Calcular una cuota sin registrarla",
            description = "Devuelve desde y hasta cuándo quedaría cubierto el socio, y el total a pagar.")
    @ApiResponse(responseCode = "200", description = "Fechas y total")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha futura")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public FeePreviewResponse preview(
            @PathVariable Long memberId, @Valid @ParameterObject FeePreviewRequest request) {
        return feeService.preview(memberId, request);
    }

    @PostMapping("/members/{memberId}/fees")
    @Operation(summary = "Registrar una cuota con su primer pago",
            description = "Solo el medio de pago es obligatorio: por defecto registra un mes completo pagado hoy. "
                    + "Con months se pagan varios meses juntos (hasta 12) y se crea una cuota por mes. Si amount es "
                    + "menor al total, la última cuota queda con saldo pendiente.")
    @ApiResponse(responseCode = "201", description = "Cuotas creadas, una por mes")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, fecha futura o monto que no corresponde")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public ResponseEntity<List<FeeResponse>> create(
            @PathVariable Long memberId, @Valid @RequestBody FeeRequest request) {
        List<FeeResponse> created = feeService.create(memberId, request);
        // Se pueden crear varias cuotas: la Location apunta al historial del socio, donde están todas.
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/fees/{feeId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pagar el saldo de una cuota",
            description = "Registra un pago en una cuota con saldo pendiente. Puede ser parcial y con otro medio de "
                    + "pago, pero no puede superar el saldo.")
    @ApiResponse(responseCode = "201", description = "Pago registrado. Devuelve la cuota actualizada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, cuota ya pagada o monto mayor al saldo")
    @ApiResponse(responseCode = "404", description = "La cuota no existe")
    public FeeResponse addPayment(@PathVariable Long feeId, @Valid @RequestBody PaymentRequest request) {
        return feeService.addPayment(feeId, request);
    }

    @PostMapping("/payments/{paymentId}/void")
    @Operation(summary = "Anular un pago cargado por error",
            description = "El pago no se borra: queda en el historial con su motivo. Si la cuota se queda sin pagos, "
                    + "también se anula. Las cuotas se anulan de la más nueva a la más vieja.")
    @ApiResponse(responseCode = "200", description = "Pago anulado. Devuelve la cuota actualizada")
    @ApiResponse(responseCode = "400", description = "Falta el motivo, ya estaba anulado o hay cuotas posteriores")
    @ApiResponse(responseCode = "404", description = "El pago no existe")
    public FeeResponse voidPayment(@PathVariable Long paymentId, @Valid @RequestBody VoidPaymentRequest request) {
        return feeService.voidPayment(paymentId, request);
    }
}
