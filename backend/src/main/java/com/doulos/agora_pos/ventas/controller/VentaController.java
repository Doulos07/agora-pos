package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import com.doulos.agora_pos.ventas.dto.venta.*;
import com.doulos.agora_pos.ventas.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
@Tag(name = "Ventas")
public class VentaController {

    private final VentaService ventaService;

    @Operation(summary = "Listar ventas por sesión de caja", description = "Requiere `ventas:ver`.")
    @ApiResponse(responseCode = "200", description = "Ventas de la sesión")
    @GetMapping("/sesion/{sesionCajaId}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<List<VentaResponse>> listarPorSesion(@PathVariable Long sesionCajaId) {
        return ResponseEntity.ok(ventaService.listarPorSesion(sesionCajaId));
    }

    @Operation(
            summary = "Listar ventas por rango horario",
            description = "Recibe `desde` y `hasta` como `OffsetDateTime` ISO-8601 (UTC). Requiere `ventas:ver`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de ventas en el rango"),
            @ApiResponse(responseCode = "400", description = "Parámetros faltantes o formato inválido", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<List<VentaResponse>> listarPorRango(
            @Parameter(description = "Fecha/hora inicial ISO-8601", example = "2026-12-01T03:00:00Z")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde,
            @Parameter(description = "Fecha/hora final ISO-8601", example = "2026-12-31T02:59:59Z")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime hasta
    ) {
        return ResponseEntity.ok(ventaService.listarPorRango(desde, hasta));
    }

    @Operation(summary = "Obtener venta por ID", description = "Requiere `ventas:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de venta"),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<VentaResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ventaService.obtenerDetalle(id));
    }

    @Operation(
            summary = "Registrar venta",
            description = "Operación idempotente (`idempotencyKey`). Valida precios, promociones, stock y medios de pago en servidor. Requiere `ventas:crear`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión, producto, cliente o medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida (stock, límite de crédito, pago inconsistente)", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('ventas:crear')")
    public ResponseEntity<VentaResponse> crear(
            @Valid @RequestBody CrearVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.registrarVenta(dto, usuario));
    }

    @Operation(summary = "Anular venta", description = "Revierte la venta generando contra-movimientos. Requiere `ventas:anular`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta anulada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La venta ya está anulada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{id}/anular")
    @PreAuthorize("hasAuthority('ventas:anular')")
    public ResponseEntity<VentaResponse> anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(ventaService.anularVenta(id, dto, usuario));
    }

    @Operation(
            summary = "Simular venta (fuente única de cálculo)",
            description = "Calcula promociones, combos, precios por bulto y recargos/descuentos por medio de pago (`CU-VEN-04`) sin persistir. Enviar `pagos` omitido/vacío mientras se escanean ítems. Requiere `ventas:crear`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Totales y desglose calculados"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto, cliente o medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/simular")
    @PreAuthorize("hasAuthority('ventas:crear')")
    public ResponseEntity<SimularVentaResponse> simular(
            @Valid @RequestBody SimularVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(ventaService.simularVenta(dto, usuario));
    }
}