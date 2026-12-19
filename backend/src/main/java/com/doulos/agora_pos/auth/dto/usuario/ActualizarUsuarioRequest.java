package com.doulos.agora_pos.auth.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.Set;

public record ActualizarUsuarioRequest(
        @NotBlank(message = "El nombre completo es obligatorio")
        String nombreCompleto,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "Formato de email inválido")
        @Size(max = 255)
        String email,

        @NotEmpty(message = "El usuario debe tener al menos un rol asignado")
        Set<Long> rolIds
) {
    public ActualizarUsuarioRequest {
        email = (email != null) ? email.trim().toLowerCase(Locale.ROOT) : null;
    }
}