package com.doulos.agora_pos.catalogo.dto.promocion;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PromocionProductoItemRequest(
        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @Positive(message = "La cantidad requerida debe ser mayor a cero")
        @Digits(integer = 11, fraction = 3)
        BigDecimal cantidadRequerida
) {}