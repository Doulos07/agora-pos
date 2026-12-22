package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.clientes.dto.cobro.CobroClienteResponse;
import com.doulos.agora_pos.clientes.dto.cobro.RegistrarCobroClienteRequest;
import com.doulos.agora_pos.clientes.service.CobroClienteService;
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
public class CobroClienteController {

    private final CobroClienteService cobroClienteService;

    @GetMapping("/cliente/{clienteId}")
    @PreAuthorize("hasAnyAuthority('clientes:cobrar', 'clientes:gestionar')")
    public ResponseEntity<List<CobroClienteResponse>> listarPorCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(cobroClienteService.listarPorCliente(clienteId));
    }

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