package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.DevolucionResponse;
import com.doulos.agora_pos.ventas.service.DevolucionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devoluciones")
@RequiredArgsConstructor
public class DevolucionController {

    private final DevolucionService devolucionService;

    @GetMapping("/venta/{ventaId}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<List<DevolucionResponse>> listarPorVenta(@PathVariable Long ventaId) {
        return ResponseEntity.ok(devolucionService.listarPorVenta(ventaId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ventas:ver')")
    public ResponseEntity<DevolucionResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(devolucionService.obtenerDetalle(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('devoluciones:crear')")
    public ResponseEntity<DevolucionResponse> crear(
            @Valid @RequestBody CrearDevolucionRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(devolucionService.registrarDevolucion(dto, usuario));
    }
}