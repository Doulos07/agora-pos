package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.clientes.dto.cliente.ActualizarClienteRequest;
import com.doulos.agora_pos.clientes.dto.cliente.ClienteResponse;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.service.ClienteService;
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
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes")
public class ClienteController {

    private final ClienteService clienteService;

    @Operation(summary = "Buscar clientes", description = "Requiere `clientes:gestionar`, `clientes:cobrar` o `ventas:crear`.")
    @ApiResponse(responseCode = "200", description = "Listado de clientes")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('clientes:gestionar', 'clientes:cobrar', 'ventas:crear')")
    public ResponseEntity<List<ClienteResponse>> buscar(
            @Parameter(description = "Texto libre para filtrar por nombre, documento o email") @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean soloActivos,
            @RequestParam(defaultValue = "false") boolean soloConDeuda
    ) {
        return ResponseEntity.ok(clienteService.buscar(texto, soloActivos, soloConDeuda));
    }

    @Operation(summary = "Obtener cliente por ID", description = "Requiere `clientes:gestionar`, `clientes:cobrar` o `ventas:crear`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('clientes:gestionar', 'clientes:cobrar', 'ventas:crear')")
    public ResponseEntity<ClienteResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.obtener(id));
    }

    @Operation(summary = "Crear cliente", description = "Requiere `clientes:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Documento duplicado o conflicto", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<ClienteResponse> crear(@Valid @RequestBody CrearClienteRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.crear(dto));
    }

    @Operation(summary = "Editar cliente", description = "Requiere `clientes:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<ClienteResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarClienteRequest dto
    ) {
        return ResponseEntity.ok(clienteService.editar(id, dto));
    }

    @Operation(summary = "Activar cliente", description = "Requiere `clientes:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente activado"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        clienteService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar cliente", description = "Requiere `clientes:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente desactivado"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        clienteService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}