package com.doulos.agora_pos.compras.dto;

import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.compras.entity.CompraPago;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CompraPagoResponse(
        Long id,
        UUID idempotencyKey,
        Long compraId,
        Long cuentaFondoId,
        String cuentaFondoNombre,
        FormaPago formaPago,
        Long sesionCajaId,
        Long usuarioId,
        String usuarioNombre,
        BigDecimal monto,
        EstadoPago estadoPagoCompra,
        BigDecimal saldoPendienteCompra,
        String comprobantePago,
        OffsetDateTime fecha
) {
    public static CompraPagoResponse fromEntity(CompraPago p, BigDecimal saldoPendiente) {
        return new CompraPagoResponse(
                p.getId(),
                p.getIdempotencyKey(),
                p.getCompra().getId(),
                p.getCuentaFondo().getId(),
                p.getCuentaFondo().getNombre(),
                p.getFormaPago(),
                p.getSesionCaja() != null ? p.getSesionCaja().getId() : null,
                p.getUsuario().getId(),
                p.getUsuario().getNombreCompleto(),
                p.getMonto(),
                p.getCompra().getEstadoPago(),
                saldoPendiente,
                p.getComprobantePago(),
                p.getFecha()
        );
    }
}