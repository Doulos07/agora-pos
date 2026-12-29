package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.clientes.dto.cobro.CobroClienteResponse;
import com.doulos.agora_pos.clientes.dto.cobro.RegistrarCobroClienteRequest;
import com.doulos.agora_pos.clientes.service.CobroClienteService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cobros-cliente")
@RequiredArgsConstructor
@Tag(name = "Cobros a clientes")
public class CobroClienteController {

    private final CobroClienteService cobroClienteService;

    @Operation(summary = "Listar cobros por cliente", description = "Requiere `clientes:cobrar` o `clientes:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial de cobros del cliente"),
            @ApiResponse(responseCode = "404", description = "Cliente no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/cliente/{clienteId}")
    @PreAuthorize("hasAnyAuthority('clientes:cobrar', 'clientes:gestionar')")
    public ResponseEntity<List<CobroClienteResponse>> listarPorCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(cobroClienteService.listarPorCliente(clienteId));
    }

    @Operation(
            summary = "Registrar cobro a cliente",
            description = "Operación idempotente (`idempotencyKey`). Requiere `clientes:cobrar` o `clientes:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cobro registrado (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cliente o cuenta de fondo no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de estado o idempotencia", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('clientes:cobrar', 'clientes:gestionar')")
    public ResponseEntity<CobroClienteResponse> registrar(
            @Valid @RequestBody RegistrarCobroClienteRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cobroClienteService.registrarCobro(dto, usuario));
    }
}