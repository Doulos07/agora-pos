package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.rol.PermisoResponse;
import com.doulos.agora_pos.auth.dto.rol.RolRequest;
import com.doulos.agora_pos.auth.dto.rol.RolResponse;
import com.doulos.agora_pos.auth.service.RolService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('usuarios:gestionar')")
@Tag(name = "Roles y permisos")
public class RolController {

    private final RolService rolService;

    @Operation(summary = "Listar roles", description = "Requiere permiso `usuarios:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de roles")
    @GetMapping
    public ResponseEntity<List<RolResponse>> listar() {
        return ResponseEntity.ok(rolService.listarRoles());
    }

    @Operation(summary = "Listar permisos disponibles", description = "Devuelve el catálogo completo de permisos RBAC. Requiere `usuarios:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de permisos")
    @GetMapping("/permisos")
    public ResponseEntity<List<PermisoResponse>> listarPermisos() {
        return ResponseEntity.ok(rolService.listarPermisos());
    }

    @Operation(summary = "Obtener rol por ID", description = "Requiere permiso `usuarios:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol encontrado"),
            @ApiResponse(responseCode = "404", description = "Rol no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<RolResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(rolService.obtenerRol(id));
    }

    @Operation(summary = "Crear rol", description = "Requiere permiso `usuarios:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rol creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Nombre de rol duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<RolResponse> crear(@Valid @RequestBody RolRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rolService.crearRol(dto));
    }

    @Operation(summary = "Editar rol", description = "Actualiza nombre y permisos asignados. Requiere `usuarios:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Rol no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<RolResponse> editar(@PathVariable Long id, @Valid @RequestBody RolRequest dto) {
        return ResponseEntity.ok(rolService.editarRol(id, dto));
    }
}