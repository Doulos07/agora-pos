package com.doulos.agora_pos.ventas.dto.venta;

import com.doulos.agora_pos.ventas.entity.Venta;
import com.doulos.agora_pos.ventas.entity.VentaItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record SimularVentaResponse(
        BigDecimal subtotalBruto,
        BigDecimal ahorroPromociones,
        BigDecimal subtotal,
        BigDecimal descuentoTotal,
        BigDecimal recargoTotal,
        BigDecimal total,
        List<VentaItemResponse> items,
        List<VentaPagoResponse> pagos
) {
    public static SimularVentaResponse fromSimulacion(Venta simulacion) {
        BigDecimal ahorroPromociones = simulacion.getItems().stream()
                .map(VentaItem::getDescuentoMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotalBruto = simulacion.getSubtotal().add(ahorroPromociones).setScale(2, RoundingMode.HALF_UP);

        return new SimularVentaResponse(
                subtotalBruto,
                ahorroPromociones,
                simulacion.getSubtotal(),
                simulacion.getDescuentoTotal(),
                simulacion.getRecargoTotal(),
                simulacion.getTotal(),
                simulacion.getItems().stream().map(VentaItemResponse::fromEntity).toList(),
                simulacion.getPagos().stream().map(VentaPagoResponse::fromEntity).toList()
        );
    }
}