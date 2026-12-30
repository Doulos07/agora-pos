package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.*;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contabilidad/cuentas-fondo")
@RequiredArgsConstructor
@Tag(name = "Cuentas de fondo")
public class CuentaFondoController {

    private final CuentaFondoService cuentaFondoService;

    @Operation(summary = "Listar cuentas de fondo", description = "Requiere `cajas:operar`, `cajas:gestionar`, `contabilidad:gestionar`, `compras:gestionar` o `clientes:cobrar`. Omite `saldoActual` sin `cajas:auditar`, `cajas:gestionar`, `compras:gestionar` o `contabilidad:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de cuentas de fondo")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar', 'compras:gestionar', 'clientes:cobrar')")
    public ResponseEntity<List<CuentaFondoResponse>> obtenerLista(
            @Parameter(description = "Si es true, devuelve solo cuentas activas")
            @RequestParam(defaultValue = "false") boolean soloActivos,
            Authentication authentication
    ) {
        List<CuentaFondoResponse> fondos = cuentaFondoService.obtenerListaCuentaFondo(soloActivos);
        if (puedeVerSaldosFondos(authentication)) {
            return ResponseEntity.ok(fondos);
        }
        return ResponseEntity.ok(fondos.stream().map(CuentaFondoResponse::sinSaldo).toList());
    }

    @Operation(summary = "Obtener cuenta de fondo por ID", description = "Requiere `cajas:operar`, `cajas:gestionar`, `contabilidad:gestionar`, `compras:gestionar` o `clientes:cobrar`. Omite `saldoActual` sin permisos de auditoría o gestión.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta de fondo encontrada"),
            @ApiResponse(responseCode = "404", description = "Cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{cuentaFondoId}")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar', 'compras:gestionar', 'clientes:cobrar')")
    public ResponseEntity<CuentaFondoResponse> obtener(
            @PathVariable Long cuentaFondoId,
            Authentication authentication
    ) {
        CuentaFondoResponse fondo = cuentaFondoService.obtenerCuentaId(cuentaFondoId);
        return ResponseEntity.ok(puedeVerSaldosFondos(authentication) ? fondo : fondo.sinSaldo());
    }

    @Operation(summary = "Crear cuenta de fondo", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta de fondo creada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado o conflicto", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponse> crear(@Valid @RequestBody CrearCuentaFondoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cuentaFondoService.crearCuenta(dto));
    }

    @Operation(summary = "Editar cuenta de fondo", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta de fondo actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{cuentaFondoId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponse> editar(
            @PathVariable Long cuentaFondoId,
            @Valid @RequestBody CuentaFondoActualizarRequest dto
    ) {
        return ResponseEntity.ok(cuentaFondoService.editarCuenta(cuentaFondoId, dto));
    }

    @Operation(summary = "Activar cuenta de fondo", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cuenta de fondo activada"),
            @ApiResponse(responseCode = "404", description = "Cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{cuentaFondoId}/activar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long cuentaFondoId) {
        cuentaFondoService.activarCuenta(cuentaFondoId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar cuenta de fondo", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cuenta de fondo desactivada"),
            @ApiResponse(responseCode = "404", description = "Cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La cuenta tiene una caja activa u otra restricción", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{cuentaFondoId}/desactivar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long cuentaFondoId) {
        cuentaFondoService.desactivarCuenta(cuentaFondoId);
        return ResponseEntity.noContent().build();
    }

    private boolean puedeVerSaldosFondos(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "cajas:auditar".equals(auth)
                        || "cajas:gestionar".equals(auth)
                        || "compras:gestionar".equals(auth)
                        || "contabilidad:gestionar".equals(auth));
    }
}