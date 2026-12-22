package com.doulos.agora_pos.configuracion.controller;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracion")
@RequiredArgsConstructor
public class ConfiguracionLocalController {

    private final ConfiguracionLocalService configuracionLocalService;

    @GetMapping
    public ResponseEntity<ConfiguracionLocalResponse> configuracionLocal (){
         return ResponseEntity.ok(configuracionLocalService.obtenerConfiguracion());
    }

    @PutMapping
    @PreAuthorize("hasAuthority('configuracion:gestionar')")
    public ResponseEntity<ConfiguracionLocalResponse> edit (
            @Valid @RequestBody ConfiguracionLocalActualizarRequest config) {

        return ResponseEntity.ok(configuracionLocalService.actualizarConfiguracion(config));

    }
}
