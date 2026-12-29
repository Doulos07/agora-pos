package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaResponse;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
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
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorías")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Listar categorías", description = "Requiere `productos:ver`.")
    @ApiResponse(responseCode = "200", description = "Listado de categorías")
    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<CategoriaResponse>> listar(
            @Parameter(description = "Si es true, devuelve solo categorías activas")
            @RequestParam(defaultValue = "false") boolean soloActivas
    ) {
        return ResponseEntity.ok(categoriaService.listar(soloActivas));
    }

    @Operation(summary = "Crear categoría", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Categoría creada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<CategoriaResponse> crear(@Valid @RequestBody CategoriaRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.crear(dto));
    }

    @Operation(summary = "Editar categoría", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categoría actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<CategoriaResponse> editar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest dto) {
        return ResponseEntity.ok(categoriaService.editar(id, dto));
    }

    @Operation(summary = "Activar categoría", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Categoría activada"),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        categoriaService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar categoría", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Categoría desactivada"),
            @ApiResponse(responseCode = "404", description = "Categoría no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        categoriaService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}