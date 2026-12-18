package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.AsignarCuentaAutomaticaRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contabilidad/cuentas-automaticas")
@RequiredArgsConstructor
public class CuentaAutomaticaController {

    private final CuentaAutomaticaService cuentaAutomaticaService;

    @GetMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<List<CuentaAutomaticaResponse>> listar() {
        return ResponseEntity.ok(cuentaAutomaticaService.listarTodas());
    }

    @PutMapping("/{concepto}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaAutomaticaResponse> asignar(
            @PathVariable ConceptoContable concepto,
            @Valid @RequestBody AsignarCuentaAutomaticaRequest dto
    ) {
        return ResponseEntity.ok(cuentaAutomaticaService.asignarCuenta(concepto, dto.cuentaContableId()));
    }
}