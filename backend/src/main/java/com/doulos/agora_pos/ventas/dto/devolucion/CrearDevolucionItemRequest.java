package com.doulos.agora_pos.ventas.dto.devolucion;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CrearDevolucionItemRequest(
        @NotNull(message = "El ítem de venta es obligatorio")
        Long ventaItemId,

        @NotNull(message = "La cantidad a devolver es obligatoria")
        @Positive(message = "La cantidad a devolver debe ser mayor a cero")
        @Digits(integer = 11, fraction = 3)
        BigDecimal cantidad,

        boolean reingresaStock
) {}