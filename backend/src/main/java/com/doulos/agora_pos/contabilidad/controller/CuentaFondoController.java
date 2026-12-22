package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.*;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contabilidad/cuentas-fondo")
@RequiredArgsConstructor
public class CuentaFondoController {

    private final CuentaFondoService cuentaFondoService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar', 'compras:gestionar', 'clientes:cobrar')")
    public ResponseEntity<List<CuentaFondoResponse>> obtenerLista(
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(cuentaFondoService.obtenerListaCuentaFondo(soloActivos));
    }

    @GetMapping("/{cuentaFondoId}")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar', 'compras:gestionar', 'clientes:cobrar')")
    public ResponseEntity<CuentaFondoResponse> obtener(@PathVariable Long cuentaFondoId) {
        return ResponseEntity.ok(cuentaFondoService.obtenerCuentaId(cuentaFondoId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponse> crear(@Valid @RequestBody CrearCuentaFondoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cuentaFondoService.crearCuenta(dto));
    }

    @PutMapping("/{cuentaFondoId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponse> editar(
            @PathVariable Long cuentaFondoId,
            @Valid @RequestBody CuentaFondoActualizarRequest dto
    ) {
        return ResponseEntity.ok(cuentaFondoService.editarCuenta(cuentaFondoId, dto));
    }

    @PatchMapping("/{cuentaFondoId}/activar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long cuentaFondoId) {
        cuentaFondoService.activarCuenta(cuentaFondoId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{cuentaFondoId}/desactivar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long cuentaFondoId) {
        cuentaFondoService.desactivarCuenta(cuentaFondoId);
        return ResponseEntity.noContent().build();
    }
}