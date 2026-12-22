package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/movimientos-fondo")
@RequiredArgsConstructor
public class MovimientoFondoController {

    private final MovimientoFondoService movimientoFondoService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'cajas:gestionar', 'contabilidad:gestionar')")
    public ResponseEntity<MovimientoFondoResponse> registrar (
            @Valid @RequestBody MovimientoFondoRequest dto,
            @AuthenticationPrincipal Usuario usuario
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(movimientoFondoService.registrarMovimiento(dto, usuario));
    }
}
