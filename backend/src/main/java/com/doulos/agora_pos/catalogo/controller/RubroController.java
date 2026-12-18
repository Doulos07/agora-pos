package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroResponse;
import com.doulos.agora_pos.catalogo.service.RubroService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rubros")
@RequiredArgsConstructor
public class RubroController {

    private final RubroService rubroService;

    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<RubroResponse>> listar(@RequestParam(defaultValue = "false") boolean soloActivos) {
        return ResponseEntity.ok(rubroService.listar(soloActivos));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<RubroResponse> crear(@Valid @RequestBody RubroRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rubroService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<RubroResponse> editar(@PathVariable Long id, @Valid @RequestBody RubroRequest dto) {
        return ResponseEntity.ok(rubroService.editar(id, dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        rubroService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        rubroService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}