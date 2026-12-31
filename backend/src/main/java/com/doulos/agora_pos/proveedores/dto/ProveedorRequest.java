package com.doulos.agora_pos.proveedores.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProveedorRequest(
        @NotBlank(message = "La razón social es obligatoria")
        @Size(max = 255, message = "La razón social no puede superar los 255 caracteres")
        String razonSocial,

        @Size(max = 255, message = "El nombre de fantasía no puede superar los 255 caracteres")
        String nombreFantasia,

        @Size(max = 20)
        String cuit,

        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 50)
        String telefono,

        @Size(max = 50)
        String telefonoOpcional
) {}