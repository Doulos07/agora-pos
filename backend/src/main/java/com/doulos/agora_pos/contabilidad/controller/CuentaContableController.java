package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/contabilidad/cuentas-contable")
@RequiredArgsConstructor
public class CuentaContableController {

    private final CuentaContableService cuentaContableService;

    @GetMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<List<CuentaContableResponse>> getCuentasContable(
            @RequestParam(required = false) TipoCuentaContable tipo,
            @RequestParam(required = false) Boolean imputable,
            @RequestParam(required = false) Boolean activo
    ) {
        return ResponseEntity.ok(cuentaContableService.obtenerCuentas(tipo, imputable, activo));
    }

    @GetMapping("{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> obtener (@PathVariable Long cuentaId){
        return ResponseEntity.ok(cuentaContableService.obtenerCuenta(cuentaId));
    }

    @PostMapping()
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> crear (@Valid @RequestBody CuentaContableRequest dto){
        CuentaContableResponse cuenta = cuentaContableService.crearCuentaContable(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(cuenta);
    }

    @PutMapping("{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> editar (
            @PathVariable Long cuentaId,
            @Valid @RequestBody CuentaContableRequest dto
    ){
        return ResponseEntity.ok(cuentaContableService.editarCuenta(cuentaId, dto));
    }

    @DeleteMapping("/{cuentaId}")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long cuentaId) {
        cuentaContableService.desactivarCuenta(cuentaId);
        return ResponseEntity.noContent().build(); // Responde 204 No Content
    }

    @PatchMapping("/{cuentaId}/activar")
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaContableResponse> activar(@PathVariable Long cuentaId) {
        return ResponseEntity.ok(cuentaContableService.activarCuenta(cuentaId));
    }
}
