package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubrosResponse;
import com.doulos.agora_pos.ventas.service.ReporteVentasService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes/ventas")
@RequiredArgsConstructor
public class ReporteVentasController {

    private final ReporteVentasService reporteVentasService;

    @GetMapping("/liquidacion-rubros")
    @PreAuthorize("hasAnyAuthority('contabilidad:gestionar', 'cajas:auditar')")
    public ResponseEntity<LiquidacionRubrosResponse> liquidacionPorRubro(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteVentasService.liquidacionPorRubro(desde, hasta));
    }
}