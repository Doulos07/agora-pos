package com.doulos.agora_pos.pedidos.dto;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.pedidos.entity.PedidoItem;

import java.math.BigDecimal;

public record PedidoItemResponse(
        Long id,
        Long productoId,
        String productoNombre,
        UnidadMedida unidadMedida,
        BigDecimal precioVentaActual,
        BigDecimal cantidad,
        boolean controlaStock
) {
    public static PedidoItemResponse fromEntity(PedidoItem item) {
        Producto p = item.getProducto();
        return new PedidoItemResponse(
                item.getId(),
                p.getId(),
                p.getNombre(),
                p.getUnidadMedida(),
                p.getPrecioVenta(),
                item.getCantidad(),
                p.isControlaStock()
        );
    }
}
