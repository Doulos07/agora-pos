// CrearVentaItemRequest.java
package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CrearVentaItemRequest(
        Long productoId,
        Long productoCodigoId,
        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
        String descripcion,
        Long rubroId,

        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor a cero")
        @Digits(integer = 11, fraction = 3)
        BigDecimal cantidad,

        // Obligatorio solo para ítems libres (sin productoId)
        @PositiveOrZero(message = "El precio unitario no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioUnitario
) {}