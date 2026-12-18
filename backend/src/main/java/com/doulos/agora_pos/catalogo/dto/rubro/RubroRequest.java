package com.doulos.agora_pos.catalogo.dto.rubro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RubroRequest(
        @NotBlank(message = "El nombre del rubro es obligatorio")
        @Size(max = 100)
        String nombre
) {}