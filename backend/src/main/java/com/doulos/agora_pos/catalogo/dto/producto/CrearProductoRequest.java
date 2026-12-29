package com.doulos.agora_pos.catalogo.dto.producto;

import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CrearProductoRequest(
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

        @NotNull(message = "El precio de compra es obligatorio")
        @PositiveOrZero(message = "El precio de compra no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioCompra,

        @NotNull(message = "El precio de venta es obligatorio")
        @PositiveOrZero(message = "El precio de venta no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioVenta,

        boolean controlaStock,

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