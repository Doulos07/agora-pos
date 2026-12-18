package com.doulos.agora_pos.ventas.dto.devolucion;

import com.doulos.agora_pos.ventas.entity.DevolucionItem;

import java.math.BigDecimal;

public record DevolucionItemResponse(
        Long id,
        Long ventaItemId,
        String descripcion,
        BigDecimal cantidad,
        BigDecimal cantidadUnidades,
        BigDecimal monto,
        boolean reingresaStock
) {
    public static DevolucionItemResponse fromEntity(DevolucionItem item) {
        return new DevolucionItemResponse(
                item.getId(),
                item.getVentaItem().getId(),
                item.getVentaItem().getDescripcion(),
                item.getCantidad(),
                item.getCantidadUnidades(),
                item.getMonto(),
                item.isReingresaStock()
        );
    }
}