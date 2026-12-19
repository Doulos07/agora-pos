package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contabilidad/reconciliacion")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPERADMIN')")
public class ReconciliacionController {

    private final ReconciliacionService reconciliacionService;

    @GetMapping("/ultimo")
    public ResponseEntity<ReporteReconciliacionResponse> obtenerUltimo() {
        return reconciliacionService.obtenerUltimoReporte()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/ejecutar")
    public ResponseEntity<ReporteReconciliacionResponse> ejecutar() {
        return ResponseEntity.ok(reconciliacionService.ejecutarAhora());
    }
}