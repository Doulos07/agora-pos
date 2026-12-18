package com.doulos.agora_pos.compras.dto;

import com.doulos.agora_pos.compras.entity.CompraItem;

import java.math.BigDecimal;

public record CompraItemResponse(
        Long id,
        Long productoId,
        String productoNombre,
        BigDecimal cantidadBultos,
        Integer unidadesPorBulto,
        BigDecimal cantidadUnidades,
        BigDecimal costoUnitario,
        BigDecimal subtotal
) {
    public static CompraItemResponse fromEntity(CompraItem item) {
        return new CompraItemResponse(
                item.getId(),
                item.getProducto().getId(),
                item.getProducto().getNombre(),
                item.getCantidadBultos(),
                item.getUnidadesPorBulto(),
                item.getCantidadUnidades(),
                item.getCostoUnitario(),
                item.calcularSubtotal()
        );
    }
}