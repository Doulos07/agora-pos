package com.doulos.agora_pos.auth.dto.auth;

import java.util.Set;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long usuarioId,
        String nombreCompleto,
        String email,
        Set<String> roles
) {}
