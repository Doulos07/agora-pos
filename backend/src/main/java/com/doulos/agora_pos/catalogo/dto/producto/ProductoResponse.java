// ProductoResponse.java
package com.doulos.agora_pos.catalogo.dto.producto;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;

import java.math.BigDecimal;

public record ProductoResponse(
        Long id,
        String sku,
        String nombre,
        Long categoriaId,
        String categoriaNombre,
        Long rubroId,
        String rubroNombre,
        Integer plu,
        UnidadMedida unidadMedida,
        BigDecimal precioCompra,
        BigDecimal precioVenta,
        boolean controlaStock,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        String imagenUrl,
        boolean activo
) {
    public static ProductoResponse fromEntity(Producto p) {
        return new ProductoResponse(
                p.getId(),
                p.getSku(),
                p.getNombre(),
                p.getCategoria().getId(),
                p.getCategoria().getNombre(),
                p.getRubro().getId(),
                p.getRubro().getNombre(),
                p.getPlu(),
                p.getUnidadMedida(),
                p.getPrecioCompra(),
                p.getPrecioVenta(),
                p.isControlaStock(),
                p.getStockActual(),
                p.getStockMinimo(),
                p.getImagenUrl(),
                p.isActivo()
        );
    }

    public ProductoResponse sinCosto() {
        return new ProductoResponse(
                id,
                sku,
                nombre,
                categoriaId,
                categoriaNombre,
                rubroId,
                rubroNombre,
                plu,
                unidadMedida,
                null,
                precioVenta,
                controlaStock,
                stockActual,
                stockMinimo,
                imagenUrl,
                activo
        );
    }
}