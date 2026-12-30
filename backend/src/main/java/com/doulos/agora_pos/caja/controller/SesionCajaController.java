package com.doulos.agora_pos.caja.controller;


import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.service.SesionCajaService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;


@RestController
@RequestMapping("/api/sesiones-caja")
@RequiredArgsConstructor
@Tag(name = "Sesiones de caja")
public class SesionCajaController {

    private final SesionCajaService sesionCajaService;

    // Endpoints operativos (Cajero): devuelven vista sin efectivoEsperado
    @Operation(summary = "Abrir sesión de caja", description = "Vista operativa sin `efectivoEsperado`. Requiere `cajas:operar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Sesión abierta"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Caja no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La caja o el usuario ya tiene una sesión abierta", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/abrir")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> abrir(
            @Valid @RequestBody CrearSesionCajaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sesionCajaService.abrirSesion(dto, usuario));
    }

    @Operation(
            summary = "Cerrar sesión de caja (arqueo ciego)",
            description = "Recibe únicamente `efectivoDeclarado` (`RN-CAJ-03`) y devuelve vista operativa sin `efectivoEsperado` ni diferencia. Permite relevo de turno en terminal compartida: cualquier operador con `cajas:operar` puede cerrar una sesión abierta quedando registrado como `usuarioCierre`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión cerrada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La sesión ya está cerrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{sesionId}/cerrar")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> cerrar(
            @PathVariable Long sesionId,
            @Valid @RequestBody CerrarSesionCajaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(sesionCajaService.cerrarSesion(sesionId, dto, usuario));
    }

    @Operation(summary = "Obtener mi sesión activa", description = "Devuelve la sesión abierta del usuario autenticado (vista operativa). Requiere `cajas:operar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión activa encontrada"),
            @ApiResponse(responseCode = "404", description = "El usuario no tiene sesión abierta", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/activa")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> obtenerMiSesionActiva(
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(sesionCajaService.buscarSesionActivaPorUsuario(usuario));
    }

    @Operation(summary = "Listar sesiones abiertas (vista operativa)", description = "Permite continuar o cerrar un turno abierto por otro cajero en una PC compartida, sin exponer `efectivoEsperado`. Requiere `cajas:operar`.")
    @ApiResponse(responseCode = "200", description = "Sesiones actualmente abiertas")
    @GetMapping("/abiertas")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<List<SesionCajaOperativaResponse>> listarAbiertas() {
        return ResponseEntity.ok(sesionCajaService.listarSesionesAbiertasOperativas());
    }

    @Operation(
            summary = "Listar historial de sesiones (auditoría)",
            description = "Incluye montos esperados y diferencias. Requiere `cajas:auditar`. Las fechas `desde`/`hasta` usan `LocalDate` (`YYYY-MM-DD`)."
    )
    @ApiResponse(responseCode = "200", description = "Historial de sesiones de caja")
    @GetMapping
    @PreAuthorize("hasAuthority('cajas:auditar')")
    public ResponseEntity<List<SesionCajaAdminResponse>> listarHistorial(
            @Parameter(description = "Filtrar por ID de caja") @RequestParam(required = false) Long cajaId,
            @Parameter(description = "Filtrar por estado de sesión") @RequestParam(required = false) EstadoCaja estado,
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(sesionCajaService.listarHistorialAdmin(cajaId, estado, desde, hasta));
    }

    @Operation(summary = "Obtener detalle de sesión (auditoría)", description = "Incluye efectivo esperado, declarado y diferencia. Requiere `cajas:auditar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle de sesión"),
            @ApiResponse(responseCode = "404", description = "Sesión no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{sesionId}")
    @PreAuthorize("hasAuthority('cajas:auditar')")
    public ResponseEntity<SesionCajaAdminResponse> buscarDetalle(@PathVariable Long sesionId) {
        return ResponseEntity.ok(sesionCajaService.buscarDetalleAdmin(sesionId));
    }


}
