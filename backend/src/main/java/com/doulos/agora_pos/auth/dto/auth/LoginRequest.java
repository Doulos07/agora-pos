package com.doulos.agora_pos.auth.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record LoginRequest(
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "Formato de email inválido")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        String password
) {
        // Normaliza antes de que corra @Valid/@Email
        public LoginRequest {
                email = (email != null) ? email.trim().toLowerCase(Locale.ROOT) : null;
        }
}