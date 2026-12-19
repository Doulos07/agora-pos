package com.doulos.agora_pos.auth.dto.rol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RolRequest(
        @NotBlank(message = "El nombre del rol es obligatorio")
        @Size(max = 100)
        String nombre,

        String descripcion,

        @NotEmpty(message = "El rol debe tener al menos un permiso asignado")
        Set<Long> permisoIds
) {}