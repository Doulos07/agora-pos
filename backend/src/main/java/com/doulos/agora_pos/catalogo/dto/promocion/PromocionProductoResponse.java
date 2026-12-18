package com.doulos.agora_pos.catalogo.dto.promocion;

import com.doulos.agora_pos.catalogo.entity.promocion.PromocionProducto;

import java.math.BigDecimal;

public record PromocionProductoResponse(
        Long productoId,
        String productoNombre,
        BigDecimal cantidadRequerida
) {
    public static PromocionProductoResponse fromEntity(PromocionProducto pp) {
        return new PromocionProductoResponse(
                pp.getProducto().getId(),
                pp.getProducto().getNombre(),
                pp.getCantidadRequerida()
        );
    }
}