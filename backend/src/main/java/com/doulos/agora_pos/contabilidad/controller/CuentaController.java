package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/contabilidad/cuenta-contable")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaContableService cuentaContableService;

    @GetMapping("{cuentaId}")
    public ResponseEntity<CuentaContableResponse> obtener (@PathVariable Long cuentaId){
        return ResponseEntity.ok(cuentaContableService.obtenerCuenta(cuentaId)
    }

    @PutMapping()
    public ResponseEntity<CuentaContableResponse> crear (@Valid @RequestBody CrearCuentaContableDTO dto){
        return ResponseEntity.ok(cuentaContableService.crearCuentaContable(dto));
    }

    @PutMapping("{cuentaId}")
    public ResponseEntity<CuentaContableResponse> editar (
            @PathVariable Long cuentaId,
            @Valid @RequestBody CrearCuentaContableDTO dto
    ){
        return ResponseEntity.ok(cuentaContableService.editarCuenta(cuentaId, dto));
    }

}
