
package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CrearVentaPagoRequest(
        @NotNull(message = "El medio de pago es obligatorio")
        Long medioPagoId,

        @NotNull(message = "El monto base es obligatorio")
        @Positive(message = "El monto base debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2)
        BigDecimal montoBase,

        // RN-PRO-07: permite quitar recargo/descuento sugerido con permiso de supervisor
        boolean omitirAjuste
) {}