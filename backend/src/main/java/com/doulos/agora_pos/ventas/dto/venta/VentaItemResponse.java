// VentaItemResponse.java
package com.doulos.agora_pos.ventas.dto.venta;

import com.doulos.agora_pos.ventas.entity.VentaItem;

import java.math.BigDecimal;

public record VentaItemResponse(
        Long id,
        Long productoId,
        Long productoCodigoId,
        Long promocionId,
        String promocionNombre,
        String descripcion,
        Long rubroId,
        String rubroNombre,
        BigDecimal cantidad,
        Integer unidadesPorBulto,
        BigDecimal cantidadUnidades,
        BigDecimal precioUnitario,
        BigDecimal descuentoMonto,
        BigDecimal subtotal
) {
    public static VentaItemResponse fromEntity(VentaItem item) {
        return new VentaItemResponse(
                item.getId(),
                item.getProducto() != null ? item.getProducto().getId() : null,
                item.getProductoCodigo() != null ? item.getProductoCodigo().getId() : null,
                item.getPromocion() != null ? item.getPromocion().getId() : null,
                item.getPromocionNombre() != null
                        ? item.getPromocionNombre()
                        : (item.getPromocion() != null ? item.getPromocion().getNombre() : null),
                item.getDescripcion(),
                item.getRubro().getId(),
                item.getRubro().getNombre(),
                item.getCantidad(),
                item.getUnidadesPorBulto(),
                item.getCantidadUnidades(),
                item.getPrecioUnitario(),
                item.getDescuentoMonto(),
                item.getSubtotal()
        );
    }
}