package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.rol.PermisoResponse;
import com.doulos.agora_pos.auth.dto.rol.RolRequest;
import com.doulos.agora_pos.auth.dto.rol.RolResponse;
import com.doulos.agora_pos.auth.service.RolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('usuarios:gestionar')")
public class RolController {

    private final RolService rolService;

    @GetMapping
    public ResponseEntity<List<RolResponse>> listar() {
        return ResponseEntity.ok(rolService.listarRoles());
    }

    @GetMapping("/permisos")
    public ResponseEntity<List<PermisoResponse>> listarPermisos() {
        return ResponseEntity.ok(rolService.listarPermisos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RolResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(rolService.obtenerRol(id));
    }

    @PostMapping
    public ResponseEntity<RolResponse> crear(@Valid @RequestBody RolRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(rolService.crearRol(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RolResponse> editar(@PathVariable Long id, @Valid @RequestBody RolRequest dto) {
        return ResponseEntity.ok(rolService.editarRol(id, dto));
    }
}