package com.doulos.agora_pos.catalogo.dto.producto;

import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ActualizarProductoRequest(
        @Size(max = 100)
        String sku,

        @NotBlank(message = "El nombre del producto es obligatorio")
        String nombre,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        @NotNull(message = "El rubro es obligatorio")
        Long rubroId,

        @Positive(message = "El PLU debe ser positivo")
        Integer plu,

        @NotNull(message = "La unidad de medida es obligatoria")
        UnidadMedida unidadMedida,

        boolean controlaStock,

        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        @Digits(integer = 11, fraction = 3)
        BigDecimal stockMinimo,

        @Size(max = 500, message = "La URL de imagen no puede superar los 500 caracteres")
        @Pattern(
                regexp = "^(https?://|/[^/]).*$",
                message = "La URL de imagen debe comenzar con http://, https:// o /"
        )
        String imagenUrl
) {}