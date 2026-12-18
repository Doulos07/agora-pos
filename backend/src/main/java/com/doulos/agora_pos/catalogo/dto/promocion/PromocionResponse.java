package com.doulos.agora_pos.catalogo.dto.promocion;

import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PromocionResponse(
        Long id,
        String nombre,
        TipoPromocion tipo,
        BigDecimal porcentajeDescuento,
        Integer cantidadRequerida,
        Integer cantidadPaga,
        BigDecimal precioPromocional,
        Long categoriaId,
        String categoriaNombre,
        Long rubroId,
        String rubroNombre,
        OffsetDateTime fechaInicio,
        OffsetDateTime fechaFin,
        boolean activo,
        List<PromocionProductoResponse> productos
) {
    public static PromocionResponse fromEntity(Promocion p) {
        List<PromocionProductoResponse> items = p.getProductos().stream()
                .map(PromocionProductoResponse::fromEntity)
                .toList();

        return new PromocionResponse(
                p.getId(),
                p.getNombre(),
                p.getTipo(),
                p.getPorcentajeDescuento(),
                p.getCantidadRequerida(),
                p.getCantidadPaga(),
                p.getPrecioPromocional(),
                p.getCategoria() != null ? p.getCategoria().getId() : null,
                p.getCategoria() != null ? p.getCategoria().getNombre() : null,
                p.getRubro() != null ? p.getRubro().getId() : null,
                p.getRubro() != null ? p.getRubro().getNombre() : null,
                p.getFechaInicio(),
                p.getFechaFin(),
                p.isActivo(),
                items
        );
    }
}