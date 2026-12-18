package com.doulos.agora_pos.clientes.dto.cobro;

import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.clientes.entity.CobroCliente;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CobroClienteResponse(
        Long id,
        UUID idempotencyKey,
        Long clienteId,
        String clienteNombre,
        Long cuentaFondoId,
        String cuentaFondoNombre,
        FormaPago formaPago,
        Long sesionCajaId,
        Long usuarioId,
        String usuarioNombre,
        BigDecimal monto,
        BigDecimal saldoClienteResultante,
        String comprobantePago,
        String observacion,
        OffsetDateTime fecha
) {
    public static CobroClienteResponse fromEntity(CobroCliente c) {
        return new CobroClienteResponse(
                c.getId(),
                c.getIdempotencyKey(),
                c.getCliente().getId(),
                c.getCliente().getNombreCompleto(),
                c.getCuentaFondo().getId(),
                c.getCuentaFondo().getNombre(),
                c.getFormaPago(),
                c.getSesionCaja() != null ? c.getSesionCaja().getId() : null,
                c.getUsuario().getId(),
                c.getUsuario().getNombreCompleto(),
                c.getMonto(),
                c.getCliente().getSaldo(),
                c.getComprobantePago(),
                c.getObservacion(),
                c.getFecha()
        );
    }
}