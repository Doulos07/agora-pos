package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoCrearDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponseDTO;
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
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar')")
    public ResponseEntity<List<CuentaFondoResponseDTO>> obtenerLista() {
        return ResponseEntity.ok(cuentaFondoService.obtenerListaCuentaFondo());
    }

    @GetMapping("/{cuentaFondoId}")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponseDTO> obtener (@PathVariable Long cuentaFondoId) {
        return ResponseEntity.ok(cuentaFondoService.obtenerCuentaId(cuentaFondoId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<CuentaFondoResponseDTO> crear (@Valid @RequestBody CuentaFondoCrearDTO dto){
        return ResponseEntity.status(HttpStatus.CREATED).body(cuentaFondoService.crearCuenta(dto));
    }

}
