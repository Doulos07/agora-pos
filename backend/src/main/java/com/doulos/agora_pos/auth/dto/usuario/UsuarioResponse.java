package com.doulos.agora_pos.auth.dto.usuario;

import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.stream.Collectors;

public record UsuarioResponse(
        Long id,
        String nombreCompleto,
        String email,
        boolean activo,
        boolean tienePin,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn,
        Set<String> roles
) {
    public static UsuarioResponse fromEntity(Usuario u) {
        Set<String> nombresRoles = u.getRoles().stream()
                .map(Rol::getNombre)
                .collect(Collectors.toSet());

        return new UsuarioResponse(
                u.getId(),
                u.getNombreCompleto(),
                u.getEmail(),
                u.isActivo(),
                u.tienePin(),
                u.getCreadoEn(),
                u.getActualizadoEn(),
                nombresRoles
        );
    }
}