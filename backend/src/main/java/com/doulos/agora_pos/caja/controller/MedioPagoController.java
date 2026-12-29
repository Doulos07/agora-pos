package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.medioPago.ActualizarMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.MedioPagoResponse;
import com.doulos.agora_pos.caja.service.MedioPagoService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medios-pago")
@RequiredArgsConstructor
@Tag(name = "Medios de pago")
public class MedioPagoController {

    private final MedioPagoService medioPagoService;

    @Operation(summary = "Listar medios de pago", description = "Requiere `ventas:crear`, `cajas:operar` o `cajas:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de medios de pago")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('ventas:crear', 'cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<List<MedioPagoResponse>> listar(
            @Parameter(description = "Si es true, devuelve solo medios de pago activos")
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(medioPagoService.listar(soloActivos));
    }

    @Operation(summary = "Obtener medio de pago por ID", description = "Requiere `ventas:crear`, `cajas:operar` o `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Medio de pago encontrado"),
            @ApiResponse(responseCode = "404", description = "Medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ventas:crear', 'cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(medioPagoService.buscar(id));
    }

    @Operation(summary = "Crear medio de pago", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Medio de pago creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> crear(@Valid @RequestBody CrearMedioPagoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medioPagoService.crear(dto));
    }

    @Operation(summary = "Editar medio de pago", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Medio de pago actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarMedioPagoRequest dto
    ) {
        return ResponseEntity.ok(medioPagoService.editar(id, dto));
    }

    @Operation(summary = "Activar medio de pago", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Medio de pago activado"),
            @ApiResponse(responseCode = "404", description = "Medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        medioPagoService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar medio de pago", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Medio de pago desactivado"),
            @ApiResponse(responseCode = "404", description = "Medio de pago no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        medioPagoService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}