package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaResponse;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<CategoriaResponse>> listar(@RequestParam(defaultValue = "false") boolean soloActivas) {
        return ResponseEntity.ok(categoriaService.listar(soloActivas));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<CategoriaResponse> crear(@Valid @RequestBody CategoriaRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<CategoriaResponse> editar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest dto) {
        return ResponseEntity.ok(categoriaService.editar(id, dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        categoriaService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        categoriaService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}