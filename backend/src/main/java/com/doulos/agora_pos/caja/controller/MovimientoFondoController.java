package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/movimientos-fondo")
@RequiredArgsConstructor
@Tag(name = "Movimientos de fondo")
public class MovimientoFondoController {

    private final MovimientoFondoService movimientoFondoService;

    @Operation(
            summary = "Listar movimientos de fondo",
            description = "Inmutable (sin `PUT`/`DELETE`). Filtra por fecha (`YYYY-MM-DD`), tipo y cuenta de fondo. Omite contrapartida contable sin `contabilidad:gestionar`. Requiere `cajas:auditar`, `cajas:gestionar` o `contabilidad:gestionar`."
    )
    @ApiResponse(responseCode = "200", description = "Listado de movimientos de fondo")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('cajas:auditar', 'cajas:gestionar', 'contabilidad:gestionar')")
    public ResponseEntity<List<MovimientoFondoResponse>> listar(
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) TipoMovimientoFondo tipo,
            @RequestParam(required = false) Long cuentaFondoId,
            Authentication authentication
    ) {
        boolean incluirContrapartida = authentication != null
                && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("contabilidad:gestionar"::equals);
        return ResponseEntity.ok(
                movimientoFondoService.listar(desde, hasta, tipo, cuentaFondoId, incluirContrapartida)
        );
    }

    @Operation(
            summary = "Registrar movimiento de fondo",
            description = "Operación idempotente (`idempotencyKey`) e inmutable. Soporta `TRANSFERENCIA`, `APORTE`, `INGRESO`, `RETIRO` y `GASTO`. Requiere `cajas:operar`, `cajas:gestionar` o `contabilidad:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Movimiento registrado (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta de fondo o sesión no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar')")
    public ResponseEntity<MovimientoFondoResponse> registrar (
            @Valid @RequestBody MovimientoFondoRequest dto,
            @AuthenticationPrincipal Usuario usuario
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(movimientoFondoService.registrarMovimiento(dto, usuario));
    }
}
