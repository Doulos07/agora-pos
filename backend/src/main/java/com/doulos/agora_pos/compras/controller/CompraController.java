package com.doulos.agora_pos.compras.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.compras.dto.*;
import com.doulos.agora_pos.compras.service.CompraPagoService;
import com.doulos.agora_pos.compras.service.CompraService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compras")
@RequiredArgsConstructor
@Tag(name = "Compras")
public class CompraController {

    private final CompraService compraService;
    private final CompraPagoService compraPagoService;

    @Operation(summary = "Listar compras", description = "Opcionalmente filtrado por proveedor. Requiere `compras:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de compras")
    @GetMapping
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<List<CompraResponse>> listar(@RequestParam(required = false) Long proveedorId) {
        return ResponseEntity.ok(compraService.listar(proveedorId));
    }

    @Operation(summary = "Obtener compra por ID", description = "Requiere `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de compra"),
            @ApiResponse(responseCode = "404", description = "Compra no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(compraService.obtenerDetalle(id));
    }

    @Operation(
            summary = "Registrar compra",
            description = "Operación idempotente (`idempotencyKey`) que ingresa stock y genera deuda/asiento. Requiere `compras:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compra registrada (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Proveedor o producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> crear(
            @Valid @RequestBody CrearCompraRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(compraService.registrarCompra(dto, usuario));
    }

    @Operation(summary = "Anular compra", description = "Revierte la compra mediante contra-movimientos. Requiere `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compra anulada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compra no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La compra ya fue anulada o tiene pagos incompatibles", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{id}/anular")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularCompraRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(compraService.anularCompra(id, dto, usuario));
    }

    @Operation(summary = "Listar pagos de una compra", description = "Requiere `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de pagos"),
            @ApiResponse(responseCode = "404", description = "Compra no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}/pagos")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<List<CompraPagoResponse>> listarPagos(@PathVariable Long id) {
        return ResponseEntity.ok(compraPagoService.listarPorCompra(id));
    }

    @Operation(
            summary = "Registrar pago de una compra",
            description = "Operación idempotente (`idempotencyKey`). Requiere `compras:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pago registrado (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Compra o cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Monto inválido o saldo pendiente excedido", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{id}/pagos")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraPagoResponse> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarCompraPagoRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(compraPagoService.registrarPago(id, dto, usuario));
    }
}