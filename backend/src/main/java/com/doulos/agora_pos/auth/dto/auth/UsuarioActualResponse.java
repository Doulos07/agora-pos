package com.doulos.agora_pos.auth.dto.auth;

import java.util.Set;

public record UsuarioActualResponse(
        Long id,
        String nombreCompleto,
        String email,
        boolean activo,
        Set<String> roles,
        Set<String> permisos
) {
}