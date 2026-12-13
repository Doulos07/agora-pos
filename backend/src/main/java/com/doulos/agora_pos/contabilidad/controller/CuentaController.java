package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/contabilidad/cuenta-contable")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaContableService cuentaContableService;

    @PutMapping()
    public ResponseEntity<CuentaContableResponse> crear (@Valid @RequestBody CrearCuentaContableDTO dto){
        return ResponseEntity.ok(cuentaContableService.crearCuentaContable(dto));
    }

}
