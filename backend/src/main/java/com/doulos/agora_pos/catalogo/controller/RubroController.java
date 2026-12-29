package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroResponse;
import com.doulos.agora_pos.catalogo.service.RubroService;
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
@RequestMapping("/api/rubros")
@RequiredArgsConstructor
@Tag(name = "Rubros")
public class RubroController {

    private final RubroService rubroService;

    @Operation(summary = "Listar rubros", description = "Requiere `productos:ver`.")
    @ApiResponse(responseCode = "200", description = "Listado de rubros")
    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<RubroResponse>> listar(
            @Parameter(description = "Si es true, devuelve solo rubros activos")
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(rubroService.listar(soloActivos));
    }

    @Operation(summary = "Crear rubro", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rubro creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<RubroResponse> crear(@Valid @RequestBody RubroRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rubroService.crear(dto));
    }

    @Operation(summary = "Editar rubro", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rubro actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Rubro no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<RubroResponse> editar(@PathVariable Long id, @Valid @RequestBody RubroRequest dto) {
        return ResponseEntity.ok(rubroService.editar(id, dto));
    }

    @Operation(summary = "Activar rubro", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rubro activado"),
            @ApiResponse(responseCode = "404", description = "Rubro no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        rubroService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar rubro", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rubro desactivado"),
            @ApiResponse(responseCode = "404", description = "Rubro no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        rubroService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}