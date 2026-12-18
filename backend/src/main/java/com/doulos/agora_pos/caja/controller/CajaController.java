package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/cajas")
@RequiredArgsConstructor
public class CajaController {

    private final CajaService cajaService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<List<CajaListResponse>> listar() {
        return ResponseEntity.ok(cajaService.listarCajas());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> crear(@Valid @RequestBody CrearCajaRequest dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(cajaService.crearCaja(dto));
    }

    @GetMapping("/{cajaId}")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> buscar(@PathVariable Long cajaId) {
        return ResponseEntity.ok(cajaService.buscarCaja(cajaId));
    }

    @PutMapping("/{cajaId}")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<CajaDetailResponse> editar(
            @PathVariable Long cajaId,
            @Valid @RequestBody CrearCajaRequest dto
    ) {
        return ResponseEntity.ok(cajaService.editarCaja(cajaId, dto));
    }

    @PatchMapping("/{cajaId}/activar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> activarCaja (@PathVariable Long cajaId){
        cajaService.activarCaja(cajaId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{cajaId}/desactivar")
    @PreAuthorize("hasAuthority('cajas:gestionar')")
    public ResponseEntity<Void> desactivarCaja (@PathVariable Long cajaId){
        cajaService.desactivarCaja(cajaId);
        return ResponseEntity.noContent().build();
    }
}
