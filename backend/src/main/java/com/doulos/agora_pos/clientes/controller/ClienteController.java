package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.clientes.dto.cliente.ActualizarClienteRequest;
import com.doulos.agora_pos.clientes.dto.cliente.ClienteResponse;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.service.ClienteService;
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
public class ClienteController {

    private final ClienteService clienteService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('clientes:gestionar', 'clientes:cobrar', 'ventas:crear')")
    public ResponseEntity<List<ClienteResponse>> buscar(
            @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean soloActivos,
            @RequestParam(defaultValue = "false") boolean soloConDeuda
    ) {
        return ResponseEntity.ok(clienteService.buscar(texto, soloActivos, soloConDeuda));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('clientes:gestionar', 'clientes:cobrar', 'ventas:crear')")
    public ResponseEntity<ClienteResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.obtener(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<ClienteResponse> crear(@Valid @RequestBody CrearClienteRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<ClienteResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarClienteRequest dto
    ) {
        return ResponseEntity.ok(clienteService.editar(id, dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        clienteService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('clientes:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        clienteService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}