package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.reporte.BalanceSumasSaldosResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroDiarioResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroMayorResponse;
import com.doulos.agora_pos.contabilidad.service.ReporteContableService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes/contabilidad")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('contabilidad:gestionar')")
@Tag(name = "Reportes contables")
public class ReporteContableController {

    private final ReporteContableService reporteContableService;

    @Operation(summary = "Obtener libro diario", description = "Requiere `contabilidad:gestionar`. Usa `LocalDate` (`YYYY-MM-DD`).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Libro diario del período"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/libro-diario")
    public ResponseEntity<LibroDiarioResponse> libroDiario(
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerLibroDiario(desde, hasta));
    }

    @Operation(summary = "Obtener libro mayor por cuenta", description = "Requiere `contabilidad:gestionar`. Usa `LocalDate` (`YYYY-MM-DD`).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimientos mayores de la cuenta"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/libro-mayor/{cuentaContableId}")
    public ResponseEntity<LibroMayorResponse> libroMayor(
            @PathVariable Long cuentaContableId,
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerLibroMayor(cuentaContableId, desde, hasta));
    }

    @Operation(summary = "Obtener balance de sumas y saldos", description = "Requiere `contabilidad:gestionar`. Usa `LocalDate` (`YYYY-MM-DD`).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Balance del período"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/sumas-saldos")
    public ResponseEntity<BalanceSumasSaldosResponse> sumasYSaldos(
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerBalanceSumasSaldos(desde, hasta));
    }
}