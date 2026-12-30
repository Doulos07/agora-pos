package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/cajas")
@RequiredArgsConstructor
@Tag(name = "Cajas")
public class CajaController {

    private final CajaService cajaService;

    @Operation(summary = "Listar cajas", description = "Requiere `cajas:operar` o `cajas:gestionar`. Para preservar el arqueo ciego (`RN-CAJ-03`), omite `saldoActual` en cajas con turno abierto sin `cajas:auditar`, `cajas:gestionar` o `contabilidad:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de cajas")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<List<CajaListResponse>> listar(Authentication authentication) {
        return ResponseEntity.ok(cajaService.listarCajas(puedeVerSaldoAbierta(authentication)));
    }

    @Operation(summary = "Crear caja", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Caja creada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado o conflicto de cuenta de fondo", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> crear(@Valid @RequestBody CrearCajaRequest dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(cajaService.crearCaja(dto));
    }

    @Operation(summary = "Obtener caja por ID", description = "Requiere `cajas:operar` o `cajas:gestionar`. Omite `saldoActual` si tiene turno abierto sin permisos de auditoría o gestión.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Caja encontrada"),
            @ApiResponse(responseCode = "404", description = "Caja no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{cajaId}")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> buscar(@PathVariable Long cajaId, Authentication authentication) {
        return ResponseEntity.ok(cajaService.buscarCaja(cajaId, puedeVerSaldoAbierta(authentication)));
    }

    @Operation(summary = "Editar caja", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Caja actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Caja no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{cajaId}")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> editar(
            @PathVariable Long cajaId,
            @Valid @RequestBody CrearCajaRequest dto
    ) {
        return ResponseEntity.ok(cajaService.editarCaja(cajaId, dto));
    }

    @Operation(summary = "Activar caja", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Caja activada"),
            @ApiResponse(responseCode = "404", description = "Caja no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{cajaId}/activar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> activarCaja (@PathVariable Long cajaId){
        cajaService.activarCaja(cajaId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar caja", description = "Requiere `cajas:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Caja desactivada"),
            @ApiResponse(responseCode = "404", description = "Caja no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La caja tiene una sesión activa u otra restricción", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{cajaId}/desactivar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> desactivarCaja (@PathVariable Long cajaId){
        cajaService.desactivarCaja(cajaId);
        return ResponseEntity.noContent().build();
    }

    private boolean puedeVerSaldoAbierta(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "cajas:auditar".equals(auth)
                        || "cajas:gestionar".equals(auth)
                        || "contabilidad:gestionar".equals(auth));
    }
}
