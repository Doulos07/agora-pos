// MovimientoStockResponse.java
package com.doulos.agora_pos.stock.dto;

import com.doulos.agora_pos.stock.entity.MovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.TipoMovimientoStock;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MovimientoStockResponse(
        Long id,
        Long productoId,
        String productoNombre,
        Long usuarioId,
        String usuarioNombre,
        TipoMovimientoStock tipo,
        DireccionMovimientoStock direccion,
        BigDecimal cantidad,
        String motivo,
        Long ventaItemId,
        Long compraItemId,
        Long devolucionItemId,
        Long pedidoItemId,
        OffsetDateTime fecha
) {
    public static MovimientoStockResponse fromEntity(MovimientoStock m) {
        return new MovimientoStockResponse(
                m.getId(),
                m.getProducto().getId(),
                m.getProducto().getNombre(),
                m.getUsuario().getId(),
                m.getUsuario().getNombreCompleto(),
                m.getTipo(),
                m.getDireccion(),
                m.getCantidad(),
                m.getMotivo(),
                m.getVentaItemId(),
                m.getCompraItemId(),
                m.getDevolucionItemId(),
                m.getPedidoItemId(),
                m.getFecha()
        );
    }
}