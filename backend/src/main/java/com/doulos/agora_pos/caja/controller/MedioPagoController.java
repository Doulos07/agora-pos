package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.medioPago.ActualizarMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.MedioPagoResponse;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medios-pago")
@RequiredArgsConstructor
public class MedioPagoController {

    private final MedioPagoService medioPagoService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ventas:crear', 'cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<List<MedioPagoResponse>> listar(
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(medioPagoService.listar(soloActivos));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ventas:crear', 'cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(medioPagoService.buscar(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> crear(@Valid @RequestBody CrearMedioPagoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medioPagoService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<MedioPagoResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarMedioPagoRequest dto
    ) {
        return ResponseEntity.ok(medioPagoService.editar(id, dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        medioPagoService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        medioPagoService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}