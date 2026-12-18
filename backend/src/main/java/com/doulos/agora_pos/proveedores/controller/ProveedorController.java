package com.doulos.agora_pos.proveedores.controller;

import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.dto.ProveedorResponse;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
public class ProveedorController {

    private final ProveedorService proveedorService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('proveedores:gestionar', 'compras:gestionar')")
    public ResponseEntity<List<ProveedorResponse>> buscar(
            @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean soloActivos,
            @RequestParam(defaultValue = "false") boolean soloConDeuda
    ) {
        return ResponseEntity.ok(proveedorService.buscar(texto, soloActivos, soloConDeuda));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('proveedores:gestionar', 'compras:gestionar')")
    public ResponseEntity<ProveedorResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(proveedorService.obtener(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<ProveedorResponse> crear(@Valid @RequestBody ProveedorRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(proveedorService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<ProveedorResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ProveedorRequest dto
    ) {
        return ResponseEntity.ok(proveedorService.editar(id, dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        proveedorService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('proveedores:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        proveedorService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}