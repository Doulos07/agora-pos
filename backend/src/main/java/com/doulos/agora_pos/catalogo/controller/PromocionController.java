package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.promocion.CrearPromocionRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionResponse;
import com.doulos.agora_pos.catalogo.service.PromocionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/promociones")
@RequiredArgsConstructor
public class PromocionController {

    private final PromocionService promocionService;

    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<PromocionResponse>> listar(
            @RequestParam(defaultValue = "false") boolean soloVigentes
    ) {
        return ResponseEntity.ok(promocionService.listar(soloVigentes));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<PromocionResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(promocionService.buscar(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<PromocionResponse> crear(@Valid @RequestBody CrearPromocionRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(promocionService.crear(dto));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        promocionService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        promocionService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}