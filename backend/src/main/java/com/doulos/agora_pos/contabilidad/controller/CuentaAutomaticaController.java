package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.AsignarCuentaAutomaticaRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contabilidad/cuentas-automaticas")
@RequiredArgsConstructor
@Tag(name = "Cuentas automáticas")
public class CuentaAutomaticaController {

    private final CuentaAutomaticaService cuentaAutomaticaService;

    @Operation(summary = "Listar asignaciones de cuentas automáticas", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de conceptos y cuentas asociadas")
    @GetMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<List<CuentaAutomaticaResponse>> listar() {
        return ResponseEntity.ok(cuentaAutomaticaService.listarTodas());
    }

    @Operation(summary = "Asignar cuenta contable a un concepto automático", description = "Requiere `contabilidad:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asignación actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "La cuenta no es imputable o incompatible", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{concepto}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaAutomaticaResponse> asignar(
            @PathVariable ConceptoContable concepto,
            @Valid @RequestBody AsignarCuentaAutomaticaRequest dto
    ) {
        return ResponseEntity.ok(cuentaAutomaticaService.asignarCuenta(concepto, dto.cuentaContableId()));
    }
}