// DevolucionResponse.java
package com.doulos.agora_pos.ventas.dto.devolucion;

import com.doulos.agora_pos.ventas.entity.Devolucion;
import com.doulos.agora_pos.ventas.entity.enums.MotivoDevolucionCategoria;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record DevolucionResponse(
        Long id,
        UUID idempotencyKey,
        Long ventaId,
        Long sesionCajaId,
        Long usuarioId,
        String usuarioNombre,
        Long medioPagoId,
        String medioPagoNombre,
        BigDecimal total,
        MotivoDevolucionCategoria motivoCategoria,
        String motivo,
        OffsetDateTime fecha,
        List<DevolucionItemResponse> items
) {
    public static DevolucionResponse fromEntity(Devolucion d) {
        List<DevolucionItemResponse> detalle = d.getItems().stream()
                .map(DevolucionItemResponse::fromEntity)
                .toList();

        return new DevolucionResponse(
                d.getId(),
                d.getIdempotencyKey(),
                d.getVenta().getId(),
                d.getSesionCaja().getId(),
                d.getUsuario().getId(),
                d.getUsuario().getNombreCompleto(),
                d.getMedioPago().getId(),
                d.getMedioPago().getNombre(),
                d.getTotal(),
                d.getMotivoCategoria(),
                d.getMotivo(),
                d.getFecha(),
                detalle
        );
    }
}