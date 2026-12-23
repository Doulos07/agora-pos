// VentaResponse.java
package com.doulos.agora_pos.ventas.dto.venta;

import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.ventas.entity.Venta;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record VentaResponse(
        Long id,
        UUID idempotencyKey,
        Long sesionCajaId,
        String cajaNombre,
        Long usuarioId,
        String usuarioNombre,
        Long clienteId,
        String clienteNombre,
        BigDecimal subtotal,
        BigDecimal descuentoTotal,
        BigDecimal recargoTotal,
        BigDecimal total,
        EstadoOperacion estado,
        OffsetDateTime fecha,
        OffsetDateTime anuladaEn,
        String anuladaPorUsuario,
        String motivoAnulacion,
        List<VentaItemResponse> items,
        List<VentaPagoResponse> pagos
) {
    public static VentaResponse fromEntity(Venta v, boolean incluirDetalle) {
        List<VentaItemResponse> items = incluirDetalle
                ? v.getItems().stream().map(VentaItemResponse::fromEntity).toList()
                : List.of();
        List<VentaPagoResponse> pagos = incluirDetalle
                ? v.getPagos().stream().map(VentaPagoResponse::fromEntity).toList()
                : List.of();
        String cajaNombre = (v.getSesionCaja() != null && v.getSesionCaja().getCaja() != null)
                ? v.getSesionCaja().getCaja().getNombre()
                : null;

        return new VentaResponse(
                v.getId(),
                v.getIdempotencyKey(),
                v.getSesionCaja().getId(),
                cajaNombre,
                v.getUsuario().getId(),
                v.getUsuario().getNombreCompleto(),
                v.getCliente() != null ? v.getCliente().getId() : null,
                v.getCliente() != null ? v.getCliente().getNombreCompleto() : null,
                v.getSubtotal(),
                v.getDescuentoTotal(),
                v.getRecargoTotal(),
                v.getTotal(),
                v.getEstado(),
                v.getFecha(),
                v.getAnuladaEn(),
                v.getAnuladaPorUsuario() != null ? v.getAnuladaPorUsuario().getNombreCompleto() : null,
                v.getMotivoAnulacion(),
                items,
                pagos
        );
    }
}