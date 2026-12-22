package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.reporte.BalanceSumasSaldosResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroDiarioResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroMayorResponse;
import com.doulos.agora_pos.contabilidad.service.ReporteContableService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes/contabilidad")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('contabilidad:gestionar')")
public class ReporteContableController {

    private final ReporteContableService reporteContableService;

    @GetMapping("/libro-diario")
    public ResponseEntity<LibroDiarioResponse> libroDiario(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerLibroDiario(desde, hasta));
    }

    @GetMapping("/libro-mayor/{cuentaContableId}")
    public ResponseEntity<LibroMayorResponse> libroMayor(
            @PathVariable Long cuentaContableId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerLibroMayor(cuentaContableId, desde, hasta));
    }

    @GetMapping("/sumas-saldos")
    public ResponseEntity<BalanceSumasSaldosResponse> sumasYSaldos(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(reporteContableService.obtenerBalanceSumasSaldos(desde, hasta));
    }
}