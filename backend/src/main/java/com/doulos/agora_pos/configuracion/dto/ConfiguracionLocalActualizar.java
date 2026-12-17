package com.doulos.agora_pos.configuracion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ConfiguracionLocalActualizar(
        @NotBlank(message = "El nombre de fantasía es obligatorio")
        String nombreFantasia,

        String razonSocial,

        @Size(max = 20, message = "El CUIT no puede superar los 20 caracteres")
        String cuit,

        String direccion,

        @Size(max = 50, message = "El teléfono no puede superar los 50 caracteres")
        String telefono,

        @NotBlank(message = "La zona horaria es obligatoria")
        @Size(max = 50, message = "La zona horaria no puede superar los 50 caracteres")
        String zonaHoraria,

        @NotNull(message = "El límite de crédito por defecto es obligatorio")
        @DecimalMin(value = "0.00", message = "El límite de crédito no puede ser negativo")
        BigDecimal limiteCreditoDefault,

        @NotNull(message = "Debe indicar si permite stock negativo")
        Boolean permiteStockNegativo
) {
}