package com.doulos.agora_pos.stock.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.stock.dto.MovimientoStockResponse;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.dto.RegistrarMermaRequest;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/stock")
@RequiredArgsConstructor
public class MovimientoStockController {

    private final MovimientoStockService movimientoStockService;

    @GetMapping("/productos/{productoId}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<MovimientoStockResponse>> listarKardex(@PathVariable Long productoId) {
        return ResponseEntity.ok(movimientoStockService.listarKardex(productoId));
    }

    @PostMapping("/mermas")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<MovimientoStockResponse> registrarMerma(
            @Valid @RequestBody RegistrarMermaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimientoStockService.registrarMerma(dto, usuario));
    }

    @PostMapping("/ajustes")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<MovimientoStockResponse> registrarAjuste(
            @Valid @RequestBody RegistrarAjusteStockRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimientoStockService.registrarAjuste(dto, usuario));
    }
}