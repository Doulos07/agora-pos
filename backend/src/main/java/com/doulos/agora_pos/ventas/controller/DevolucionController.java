package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.DevolucionResponse;
import com.doulos.agora_pos.ventas.service.DevolucionService;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/devoluciones")
@RequiredArgsConstructor
@Tag(name = "Devoluciones")
public class DevolucionController {

    private final DevolucionService devolucionService;

    @Operation(
            summary = "Listar devoluciones por rango de fechas",
            description = "Las fechas `desde`/`hasta` usan `LocalDate` (`YYYY-MM-DD`). Requiere `devoluciones:crear`, `cajas:auditar` o `contabilidad:gestionar`."
    )
    @ApiResponse(responseCode = "200", description = "Listado de devoluciones")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('devoluciones:crear', 'cajas:auditar', 'contabilidad:gestionar')")
    public ResponseEntity<List<DevolucionResponse>> listar(
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(devolucionService.listarPorRango(desde, hasta));
    }

    @Operation(summary = "Listar devoluciones de una venta", description = "Requiere `ventas:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de devoluciones"),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/venta/{ventaId}")
    @PreAuthorize("hasAnyAuthority('ventas:ver', 'devoluciones:crear', 'cajas:auditar', 'contabilidad:gestionar')")
    public ResponseEntity<List<DevolucionResponse>> listarPorVenta(@PathVariable Long ventaId) {
        return ResponseEntity.ok(devolucionService.listarPorVenta(ventaId));
    }

    @Operation(summary = "Obtener devolución por ID", description = "Requiere `ventas:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de la devolución"),
            @ApiResponse(responseCode = "404", description = "Devolución no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ventas:ver', 'devoluciones:crear', 'cajas:auditar', 'contabilidad:gestionar')")
    public ResponseEntity<DevolucionResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(devolucionService.obtenerDetalle(id));
    }

    @Operation(
            summary = "Registrar devolución",
            description = "Operación idempotente (`idempotencyKey`). Requiere `devoluciones:crear`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Devolución registrada (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Venta, sesión o medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('devoluciones:crear')")
    public ResponseEntity<DevolucionResponse> crear(
            @Valid @RequestBody CrearDevolucionRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(devolucionService.registrarDevolucion(dto, usuario));
    }
}