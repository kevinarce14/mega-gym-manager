package com.megagym.report;

import java.time.YearMonth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reportes", description = "Caja del mes, pagos pendientes, altas y bajas")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** Spring convierte "2026-12" en un YearMonth, igual que un id de texto en un Long. */
    @GetMapping("/cash")
    @Operation(summary = "Caja del mes",
            description = "Total cobrado, desglose por medio de pago, socios que pagaron, pagos por día y bebidas. "
                    + "Cuenta los pagos por su fecha, sin los anulados.")
    @ApiResponse(responseCode = "200", description = "Caja del mes (en cero si no hubo cobros)")
    @ApiResponse(responseCode = "400", description = "El mes no tiene el formato AAAA-MM")
    public CashReport cash(
            @Parameter(description = "AAAA-MM. Por defecto, el mes actual", schema = @Schema(type = "string", example = "2026-12"))
            @RequestParam(required = false) YearMonth month) {
        return reportService.cash(month);
    }

    @GetMapping("/debtors")
    @Operation(summary = "Pagos pendientes",
            description = "Socios con la cuota vencida o con saldo pendiente, primero los más atrasados. "
                    + "Los inactivos aparecen solo si deben un saldo.")
    @ApiResponse(responseCode = "200", description = "Socios que deben y total adeudado")
    public DebtorsReport debtors() {
        return reportService.debtors();
    }

    @GetMapping("/members-movement")
    @Operation(summary = "Altas y bajas del mes",
            description = "Socios nuevos, los que volvieron y los que se dieron de baja. "
                    + "No cuenta las bajas que se deshicieron el mismo día.")
    @ApiResponse(responseCode = "200", description = "Movimientos del mes, por fecha")
    @ApiResponse(responseCode = "400", description = "El mes no tiene el formato AAAA-MM")
    public MembersMovementReport membersMovement(
            @Parameter(description = "AAAA-MM. Por defecto, el mes actual", schema = @Schema(type = "string", example = "2026-12"))
            @RequestParam(required = false) YearMonth month) {
        return reportService.membersMovement(month);
    }
}
