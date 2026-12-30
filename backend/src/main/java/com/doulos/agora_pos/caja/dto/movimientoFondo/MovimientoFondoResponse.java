package com.doulos.agora_pos.caja.dto.movimientoFondo;

import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MovimientoFondoResponse(
        Long id,
        UUID idempotencyKey,
        TipoMovimientoFondo tipo,
        Long cuentaOrigenId,
        String cuentaOrigenNombre,
        Long cuentaDestinoId,
        String cuentaDestinoNombre,
        Long cuentaContableContrapartidaId,
        String cuentaContableContrapartidaCodigo,
        String cuentaContableContrapartidaNombre,
        Long sesionCajaId,
        Long usuarioId,
        String usuarioNombre,
        BigDecimal monto,
        String motivo,
        OffsetDateTime fecha
) {
    public static MovimientoFondoResponse fromEntity(MovimientoFondo m) {
        CuentaFondo origen = m.getCuentaFondoOrigen();
        CuentaFondo destino = m.getCuentaFondoDestino();
        CuentaContable contrapartida = m.getCuentaContableContrapartida();

        return new MovimientoFondoResponse(
                m.getId(),
                m.getIdempotencyKey(),
                m.getTipo(),
                origen != null ? origen.getId() : null,
                origen != null ? origen.getNombre() : null,
                destino != null ? destino.getId() : null,
                destino != null ? destino.getNombre() : null,
                contrapartida != null ? contrapartida.getId() : null,
                contrapartida != null ? contrapartida.getCodigo() : null,
                contrapartida != null ? contrapartida.getNombre() : null,
                m.getSesionCaja() != null ? m.getSesionCaja().getId() : null,
                m.getUsuario().getId(),
                m.getUsuario().getNombreCompleto(),
                m.getMonto(),
                m.getMotivo(),
                m.getFecha()
        );
    }

    public MovimientoFondoResponse sinContrapartida() {
        return new MovimientoFondoResponse(
                id,
                idempotencyKey,
                tipo,
                cuentaOrigenId,
                cuentaOrigenNombre,
                cuentaDestinoId,
                cuentaDestinoNombre,
                null,
                null,
                null,
                sesionCajaId,
                usuarioId,
                usuarioNombre,
                monto,
                motivo,
                fecha
        );
    }
}