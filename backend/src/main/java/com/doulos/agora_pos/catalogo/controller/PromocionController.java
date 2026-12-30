package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.promocion.CrearPromocionRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionResponse;
import com.doulos.agora_pos.catalogo.service.PromocionService;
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
@RequestMapping("/api/promociones")
@RequiredArgsConstructor
@Tag(name = "Promociones")
public class PromocionController {

    private final PromocionService promocionService;

    @Operation(summary = "Listar promociones", description = "Requiere `productos:ver`.")
    @ApiResponse(responseCode = "200", description = "Listado de promociones")
    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<PromocionResponse>> listar(
            @Parameter(description = "Si es true, devuelve solo promociones vigentes")
            @RequestParam(defaultValue = "false") boolean soloVigentes
    ) {
        return ResponseEntity.ok(promocionService.listar(soloVigentes));
    }

    @Operation(summary = "Obtener promoción por ID", description = "Requiere `productos:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Promoción encontrada"),
            @ApiResponse(responseCode = "404", description = "Promoción no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<PromocionResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(promocionService.buscar(id));
    }

    @Operation(summary = "Crear promoción", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Promoción creada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<PromocionResponse> crear(@Valid @RequestBody CrearPromocionRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(promocionService.crear(dto));
    }

    @Operation(
            summary = "Editar promoción",
            description = "Permite actualizar nombre, regla, vigencia, alcance y productos incluidos sin cambiar el `tipo`. Las ventas previas conservan su snapshot `promocionNombre`. Requiere `productos:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Promoción actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Promoción no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Cambio de tipo o regla de negocio inválida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<PromocionResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody CrearPromocionRequest dto
    ) {
        return ResponseEntity.ok(promocionService.editar(id, dto));
    }

    @Operation(summary = "Activar promoción", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Promoción activada"),
            @ApiResponse(responseCode = "404", description = "Promoción no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        promocionService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar promoción", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Promoción desactivada"),
            @ApiResponse(responseCode = "404", description = "Promoción no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        promocionService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}