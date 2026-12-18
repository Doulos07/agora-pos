package com.doulos.agora_pos.catalogo.dto.producto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CambiarPreciosRequest(
        @NotNull(message = "El precio de compra es obligatorio")
        @PositiveOrZero(message = "El precio de compra no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioCompra,

        @NotNull(message = "El precio de venta es obligatorio")
        @PositiveOrZero(message = "El precio de venta no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioVenta
) {}