package com.doulos.agora_pos.compras.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CrearCompraItemRequest(
        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @NotNull(message = "La cantidad de bultos es obligatoria")
        @Positive(message = "La cantidad de bultos debe ser mayor a cero")
        @Digits(integer = 11, fraction = 3)
        BigDecimal cantidadBultos,

        @NotNull(message = "Las unidades por bulto son obligatorias")
        @Positive(message = "Las unidades por bulto deben ser mayores a cero")
        Integer unidadesPorBulto,

        @NotNull(message = "El costo unitario es obligatorio")
        @PositiveOrZero(message = "El costo unitario no puede ser negativo")
        @Digits(integer = 10, fraction = 4)
        BigDecimal costoUnitario
) {}