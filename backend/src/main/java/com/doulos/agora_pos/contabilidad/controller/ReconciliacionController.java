package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Reconciliación")
public class ReconciliacionController {

    private final ReconciliacionService reconciliacionService;

    @Operation(summary = "Obtener último reporte de reconciliación", description = "Requiere rol `SUPERADMIN`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Último reporte disponible"),
            @ApiResponse(responseCode = "204", description = "Todavía no se ejecutó ninguna reconciliación")
    })
    @GetMapping("/ultimo")
    public ResponseEntity<ReporteReconciliacionResponse> obtenerUltimo() {
        return reconciliacionService.obtenerUltimoReporte()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Operation(summary = "Ejecutar reconciliación de cachés", description = "Ejecuta manualmente la reconciliación contable/operativa (`RN-CON-10`). Requiere rol `SUPERADMIN`.")
    @ApiResponse(responseCode = "200", description = "Resultado de la reconciliación ejecutada")
    @PostMapping("/ejecutar")
    public ResponseEntity<ReporteReconciliacionResponse> ejecutar() {
        return ResponseEntity.ok(reconciliacionService.ejecutarAhora());
    }
}