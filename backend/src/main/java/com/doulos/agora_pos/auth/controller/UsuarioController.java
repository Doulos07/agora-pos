package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.usuario.ActualizarUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.CambiarPasswordRequest;
import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.UsuarioResponse;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('usuarios:gestionar')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar(
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(usuarioService.listar(soloActivos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody CrearUsuarioRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioRequest dto
    ) {
        return ResponseEntity.ok(usuarioService.editar(id, dto));
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> cambiarPassword(
            @PathVariable Long id,
            @Valid @RequestBody CambiarPasswordRequest dto
    ) {
        usuarioService.cambiarPassword(id, dto);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activar")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        usuarioService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<Void> desactivar(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioActual
    ) {
        usuarioService.desactivar(id, usuarioActual);
        return ResponseEntity.noContent().build();
    }
}