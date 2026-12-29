package com.doulos.agora_pos.catalogo.dto.producto;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;

import java.math.BigDecimal;

public record ProductoCodigoResponse(
        Long id,
        Long productoId,
        String productoNombre,
        Long rubroId,
        String categoriaNombre,
        String imagenUrl,
        UnidadMedida unidadMedida,
        String codigo,
        Integer unidadesPorBulto,
        BigDecimal precioEspecial,
        BigDecimal precioPresentacion
) {
    public static ProductoCodigoResponse fromEntity(ProductoCodigo pc) {
        Producto p = pc.getProducto();
        return new ProductoCodigoResponse(
                pc.getId(),
                p.getId(),
                p.getNombre(),
                p.getRubro().getId(),
                p.getCategoria().getNombre(),
                p.getImagenUrl(),
                p.getUnidadMedida(),
                pc.getCodigo(),
                pc.getUnidadesPorBulto(),
                pc.getPrecioEspecial(),
                pc.calcularPrecioPresentacion()
        );
    }
}