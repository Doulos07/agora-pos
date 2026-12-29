package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/movimientos-fondo")
@RequiredArgsConstructor
@Tag(name = "Movimientos de fondo")
public class MovimientoFondoController {

    private final MovimientoFondoService movimientoFondoService;

    @Operation(
            summary = "Registrar movimiento de fondo",
            description = "Operación idempotente (`idempotencyKey`) e inmutable (`POST` únicamente). Soporta `TRANSFERENCIA`, `APORTE`, `INGRESO`, `RETIRO` y `GASTO`. Requiere `cajas:operar`, `cajas:gestionar` o `contabilidad:gestionar`."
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
