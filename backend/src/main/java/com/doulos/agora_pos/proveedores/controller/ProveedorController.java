package com.doulos.agora_pos.proveedores.controller;

import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.dto.ProveedorResponse;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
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
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
@Tag(name = "Proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    @Operation(summary = "Buscar proveedores", description = "Requiere `proveedores:gestionar` o `compras:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de proveedores")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('proveedores:gestionar', 'compras:gestionar')")
    public ResponseEntity<List<ProveedorResponse>> buscar(
            @Parameter(description = "Texto libre para filtrar por razón social, CUIT o email") @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean soloActivos,
            @RequestParam(defaultValue = "false") boolean soloConDeuda
    ) {
        return ResponseEntity.ok(proveedorService.buscar(texto, soloActivos, soloConDeuda));
    }

    @Operation(summary = "Obtener proveedor por ID", description = "Requiere `proveedores:gestionar` o `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proveedor encontrado"),
            @ApiResponse(responseCode = "404", description = "Proveedor no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('proveedores:gestionar', 'compras:gestionar')")
    public ResponseEntity<ProveedorResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(proveedorService.obtener(id));
    }

    @Operation(summary = "Crear proveedor", description = "Requiere `proveedores:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Proveedor creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "CUIT duplicado o conflicto", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<ProveedorResponse> crear(@Valid @RequestBody ProveedorRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(proveedorService.crear(dto));
    }

    @Operation(summary = "Editar proveedor", description = "Requiere `proveedores:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proveedor actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Proveedor no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<ProveedorResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ProveedorRequest dto
    ) {
        return ResponseEntity.ok(proveedorService.editar(id, dto));
    }

    @Operation(summary = "Activar proveedor", description = "Requiere `proveedores:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Proveedor activado"),
            @ApiResponse(responseCode = "404", description = "Proveedor no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        proveedorService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar proveedor", description = "Requiere `proveedores:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Proveedor desactivado"),
            @ApiResponse(responseCode = "404", description = "Proveedor no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        proveedorService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}