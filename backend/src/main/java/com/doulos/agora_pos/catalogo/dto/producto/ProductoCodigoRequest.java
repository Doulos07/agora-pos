package com.doulos.agora_pos.catalogo.dto.producto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductoCodigoRequest(
        @NotBlank(message = "El código de barras es obligatorio")
        @Size(max = 50)
        String codigo,

        @NotNull(message = "Las unidades por bulto son obligatorias")
        @Positive(message = "Las unidades por bulto deben ser mayores a cero")
        Integer unidadesPorBulto,

        @Positive(message = "El precio especial debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioEspecial
) {}