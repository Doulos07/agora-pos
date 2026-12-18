package com.doulos.agora_pos.compras.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.compras.dto.*;
import com.doulos.agora_pos.compras.service.CompraPagoService;
import com.doulos.agora_pos.compras.service.CompraService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compras")
@RequiredArgsConstructor
public class CompraController {

    private final CompraService compraService;
    private final CompraPagoService compraPagoService;

    @GetMapping
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<List<CompraResponse>> listar(@RequestParam(required = false) Long proveedorId) {
        return ResponseEntity.ok(compraService.listar(proveedorId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(compraService.obtenerDetalle(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> crear(
            @Valid @RequestBody CrearCompraRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(compraService.registrarCompra(dto, usuario));
    }

    @PostMapping("/{id}/anular")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraResponse> anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularCompraRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(compraService.anularCompra(id, dto, usuario));
    }

    @GetMapping("/{id}/pagos")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<List<CompraPagoResponse>> listarPagos(@PathVariable Long id) {
        return ResponseEntity.ok(compraPagoService.listarPorCompra(id));
    }

    @PostMapping("/{id}/pagos")
    @PreAuthorize("hasAuthority('compras:gestionar')")
    public ResponseEntity<CompraPagoResponse> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarCompraPagoRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(compraPagoService.registrarPago(id, dto, usuario));
    }
}