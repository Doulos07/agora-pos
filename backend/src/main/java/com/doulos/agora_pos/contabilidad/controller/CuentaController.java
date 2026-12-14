package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/contabilidad/cuenta-contable")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaContableService cuentaContableService;

    @GetMapping
    public ResponseEntity<List<CuentaContableResponse>> getCuentasContable() {
        return ResponseEntity.ok(cuentaContableService.obtenerCuentas());
    }

    @GetMapping("{cuentaId}")
    public ResponseEntity<CuentaContableResponse> obtener (@PathVariable Long cuentaId){
        return ResponseEntity.ok(cuentaContableService.obtenerCuenta(cuentaId));
    }

    @PutMapping()
    public ResponseEntity<CuentaContableResponse> crear (@Valid @RequestBody CrearCuentaContableDTO dto){
        CuentaContableResponse cuenta = cuentaContableService.crearCuentaContable(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(cuenta);
    }

    @PutMapping("{cuentaId}")
    public ResponseEntity<CuentaContableResponse> editar (
            @PathVariable Long cuentaId,
            @Valid @RequestBody CrearCuentaContableDTO dto
    ){
        return ResponseEntity.ok(cuentaContableService.editarCuenta(cuentaId, dto));
    }

    @DeleteMapping("/{cuentaId}")
    public ResponseEntity<Void> desactivar(@PathVariable Long cuentaId) {
        cuentaContableService.desactivarCuenta(cuentaId);
        return ResponseEntity.noContent().build(); // Responde 204 No Content
    }

    @PatchMapping("/{cuentaId}/activar")
    public ResponseEntity<CuentaContableResponse> activar(@PathVariable Long cuentaId) {
        return ResponseEntity.ok(cuentaContableService.activarCuenta(cuentaId));
    }
}
