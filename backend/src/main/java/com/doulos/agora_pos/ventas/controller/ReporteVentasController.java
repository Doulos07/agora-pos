package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubrosResponse;
import com.doulos.agora_pos.ventas.service.ReporteVentasService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes/ventas")
@RequiredArgsConstructor
@Tag(name = "Reportes de ventas")
public class ReporteVentasController {

    private final ReporteVentasService reporteVentasService;

    @Operation(
            summary = "Liquidación de ventas por rubro",
            description = "Requiere `contabilidad:gestionar` o `cajas:auditar`. Usa `LocalDate` (`YYYY-MM-DD`)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen de ventas por rubro"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido o faltante", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/liquidacion-rubros")
    @PreAuthorize("hasAnyAuthority('contabilidad:gestionar', 'cajas:auditar')")
    public ResponseEntity<LiquidacionRubrosResponse> liquidacionPorRubro(
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteVentasService.liquidacionPorRubro(desde, hasta));
    }
}