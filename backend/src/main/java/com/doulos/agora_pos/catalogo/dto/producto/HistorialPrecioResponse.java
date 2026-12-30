package com.doulos.agora_pos.catalogo.dto.producto;

import com.doulos.agora_pos.catalogo.entity.HistorialPrecio;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record HistorialPrecioResponse(
        Long id,
        Long productoId,
        String usuarioNombre,
        BigDecimal precioCompraAnterior,
        BigDecimal precioCompraNuevo,
        BigDecimal precioVentaAnterior,
        BigDecimal precioVentaNuevo,
        OffsetDateTime fecha
) {
    public static HistorialPrecioResponse fromEntity(HistorialPrecio h) {
        return new HistorialPrecioResponse(
                h.getId(),
                h.getProducto().getId(),
                h.getUsuario().getNombreCompleto(),
                h.getPrecioCompraAnterior(),
                h.getPrecioCompraNuevo(),
                h.getPrecioVentaAnterior(),
                h.getPrecioVentaNuevo(),
                h.getFecha()
        );
    }

    public HistorialPrecioResponse sinCosto() {
        return new HistorialPrecioResponse(
                id,
                productoId,
                usuarioNombre,
                null,
                null,
                precioVentaAnterior,
                precioVentaNuevo,
                fecha
        );
    }
}