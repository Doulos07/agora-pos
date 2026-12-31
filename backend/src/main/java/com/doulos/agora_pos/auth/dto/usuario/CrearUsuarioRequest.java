package com.doulos.agora_pos.auth.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.Set;

public record CrearUsuarioRequest(
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 255, message = "El nombre completo no puede superar los 255 caracteres")
        String nombreCompleto,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "Formato de email inválido")
        @Size(max = 255)
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres")
        String password,

        @NotEmpty(message = "El usuario debe tener al menos un rol asignado")
        Set<Long> rolIds
) {
    public CrearUsuarioRequest {
        email = (email != null) ? email.trim().toLowerCase(Locale.ROOT) : null;
    }
}