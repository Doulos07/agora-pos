package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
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
@RequestMapping("/api/contabilidad/asientos")
@RequiredArgsConstructor
public class AsientoContableController {

    private final AsientoContableService asientoContableService;

    @PostMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<AsientoContableDetailResponse> crearManual(
            @Valid @RequestBody CrearAsientoContableRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        AsientoContableDetailResponse creado = asientoContableService.crearAsientoManual(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}