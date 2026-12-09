package com.doulos.agora_pos.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "El emial es obligatorio")
        @Email(message = "Formato de emial invalido")
        String email,

        @NotBlank(message = "la contraseña es obligatoria")
        String password
) {}
