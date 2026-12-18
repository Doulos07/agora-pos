// VentaPagoResponse.java
package com.doulos.agora_pos.ventas.dto.venta;

import com.doulos.agora_pos.ventas.entity.VentaPago;

import java.math.BigDecimal;

public record VentaPagoResponse(
        Long id,
        Long medioPagoId,
        String medioPagoNombre,
        BigDecimal montoBase,
        BigDecimal recargo,
        BigDecimal descuento,
        BigDecimal monto
) {
    public static VentaPagoResponse fromEntity(VentaPago pago) {
        return new VentaPagoResponse(
                pago.getId(),
                pago.getMedioPago().getId(),
                pago.getMedioPago().getNombre(),
                pago.getMontoBase(),
                pago.getRecargo(),
                pago.getDescuento(),
                pago.getMonto()
        );
    }
}