package com.doulos.agora_pos.compras.dto;

import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CompraResponse(
        Long id,
        UUID idempotencyKey,
        Long proveedorId,
        String proveedorRazonSocial,
        Long usuarioId,
        String usuarioNombre,
        String nroComprobante,
        EstadoOperacion estado,
        EstadoPago estadoPago,
        BigDecimal total,
        OffsetDateTime fecha,
        OffsetDateTime anuladaEn,
        String anuladaPorUsuario,
        String motivoAnulacion,
        List<CompraItemResponse> items
) {
    public static CompraResponse fromEntity(Compra c, boolean incluirItems) {
        List<CompraItemResponse> detalle = incluirItems
                ? c.getItems().stream().map(CompraItemResponse::fromEntity).toList()
                : List.of();

        return new CompraResponse(
                c.getId(),
                c.getIdempotencyKey(),
                c.getProveedor().getId(),
                c.getProveedor().getRazonSocial(),
                c.getUsuario().getId(),
                c.getUsuario().getNombreCompleto(),
                c.getNroComprobante(),
                c.getEstado(),
                c.getEstadoPago(),
                c.getTotal(),
                c.getFecha(),
                c.getAnuladaEn(),
                c.getAnuladaPorUsuario() != null ? c.getAnuladaPorUsuario().getNombreCompleto() : null,
                c.getMotivoAnulacion(),
                detalle
        );
    }
}