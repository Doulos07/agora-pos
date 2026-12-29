package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/contabilidad/cuentas-contable")
@RequiredArgsConstructor
@Tag(name = "Plan de cuentas")
public class CuentaContableController {

    private final CuentaContableService cuentaContableService;

    @Operation(summary = "Listar plan de cuentas", description = "Ruta en singular (`/api/contabilidad/cuentas-contable`). Requiere `contabilidad:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de cuentas contables")
    @GetMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<List<CuentaContableResponse>> getCuentasContable(
            @RequestParam(required = false) TipoCuentaContable tipo,
            @RequestParam(required = false) Boolean imputable,
            @RequestParam(required = false) Boolean activo
    ) {
        return ResponseEntity.ok(cuentaContableService.obtenerCuentas(tipo, imputable, activo));
    }

    @Operation(summary = "Obtener cuenta contable por ID", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta contable encontrada"),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> obtener (@PathVariable Long cuentaId){
        return ResponseEntity.ok(cuentaContableService.obtenerCuenta(cuentaId));
    }

    @Operation(summary = "Crear cuenta contable", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta contable creada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código duplicado o conflicto", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping()
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> crear (@Valid @RequestBody CuentaContableRequest dto){
        CuentaContableResponse cuenta = cuentaContableService.crearCuentaContable(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(cuenta);
    }

    @Operation(summary = "Editar cuenta contable", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta contable actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> editar (
            @PathVariable Long cuentaId,
            @Valid @RequestBody CuentaContableRequest dto
    ){
        return ResponseEntity.ok(cuentaContableService.editarCuenta(cuentaId, dto));
    }

    @Operation(summary = "Desactivar cuenta contable", description = "Baja lógica de la cuenta. Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cuenta contable desactivada"),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La cuenta está en uso o tiene hijas activas", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long cuentaId) {
        cuentaContableService.desactivarCuenta(cuentaId);
        return ResponseEntity.noContent().build(); // Responde 204 No Content
    }

    @Operation(summary = "Activar cuenta contable", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta contable activada"),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{cuentaId}/activar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> activar(@PathVariable Long cuentaId) {
        return ResponseEntity.ok(cuentaContableService.activarCuenta(cuentaId));
    }
}
