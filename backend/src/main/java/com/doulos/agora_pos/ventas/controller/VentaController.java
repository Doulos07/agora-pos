package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.ventas.dto.venta.*;
import com.doulos.agora_pos.ventas.service.VentaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {

    private final VentaService ventaService;

    @GetMapping("/sesion/{sesionCajaId}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<List<VentaResponse>> listarPorSesion(@PathVariable Long sesionCajaId) {
        return ResponseEntity.ok(ventaService.listarPorSesion(sesionCajaId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<List<VentaResponse>> listarPorRango(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime hasta
    ) {
        return ResponseEntity.ok(ventaService.listarPorRango(desde, hasta));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<VentaResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ventaService.obtenerDetalle(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ventas:crear')")
    public ResponseEntity<VentaResponse> crear(
            @Valid @RequestBody CrearVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.registrarVenta(dto, usuario));
    }

    @PostMapping("/{id}/anular")
    @PreAuthorize("hasAuthority('ventas:anular')")
    public ResponseEntity<VentaResponse> anular(
            @PathVariable Long id,
            @Valid @RequestBody AnularVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(ventaService.anularVenta(id, dto, usuario));
    }

    @PostMapping("/simular")
    @PreAuthorize("hasAuthority('ventas:crear')")
    public ResponseEntity<SimularVentaResponse> simular(
            @Valid @RequestBody SimularVentaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(ventaService.simularVenta(dto, usuario));
    }
}