package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/caja")
@RequiredArgsConstructor
public class CajaController {

    private final CajaService cajaService;

    @GetMapping
    public ResponseEntity<List<CajaListResponse>> listar() {
        return ResponseEntity.ok(cajaService.listarCajas());
    }

    @PostMapping
    public ResponseEntity<CajaDetailResponse> crear(@Valid @RequestBody CrearCajaRequest dto){
        return ResponseEntity.ok(cajaService.crearCaja(dto));
    }

}
