package com.doulos.agora_pos.caja.entity.enums;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.movimiento.AporteFondo;
import com.doulos.agora_pos.caja.entity.movimiento.GastoFondo;
import com.doulos.agora_pos.caja.entity.movimiento.IngresoFondo;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.movimiento.RetiroFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.movimiento.TransferenciaFondo;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
public enum TipoMovimientoFondo {

    TRANSFERENCIA(true, true, null) {
        @Override
        public MovimientoFondo crear(
                UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
                CuentaContable contrapartida, SesionCaja sesionCaja,
                Usuario usuario, BigDecimal monto, String motivo
        ) {
            return new TransferenciaFondo(idempotencyKey, origen, destino, sesionCaja, usuario, monto, motivo);
        }
    },
    APORTE(false, true, TipoCuentaContable.PATRIMONIO_NETO) {
        @Override
        public MovimientoFondo crear(
                UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
                CuentaContable contrapartida, SesionCaja sesionCaja,
                Usuario usuario, BigDecimal monto, String motivo
        ) {
            return new AporteFondo(idempotencyKey, destino, contrapartida, sesionCaja, usuario, monto, motivo);
        }
    },
    INGRESO(false, true, TipoCuentaContable.INGRESO) {
        @Override
        public MovimientoFondo crear(
                UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
                CuentaContable contrapartida, SesionCaja sesionCaja,
                Usuario usuario, BigDecimal monto, String motivo
        ) {
            return new IngresoFondo(idempotencyKey, destino, contrapartida, sesionCaja, usuario, monto, motivo);
        }
    },
    RETIRO(true, false, TipoCuentaContable.PATRIMONIO_NETO) {
        @Override
        public MovimientoFondo crear(
                UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
                CuentaContable contrapartida, SesionCaja sesionCaja,
                Usuario usuario, BigDecimal monto, String motivo
        ) {
            return new RetiroFondo(idempotencyKey, origen, contrapartida, sesionCaja, usuario, monto, motivo);
        }
    },
    GASTO(true, false, TipoCuentaContable.EGRESO) {
        @Override
        public MovimientoFondo crear(
                UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
                CuentaContable contrapartida, SesionCaja sesionCaja,
                Usuario usuario, BigDecimal monto, String motivo
        ) {
            return new GastoFondo(idempotencyKey, origen, contrapartida, sesionCaja, usuario, monto, motivo);
        }
    };

    private final boolean requiereOrigen;
    private final boolean requiereDestino;
    private final TipoCuentaContable tipoContrapartida;

    TipoMovimientoFondo(boolean requiereOrigen, boolean requiereDestino, TipoCuentaContable tipoContrapartida) {
        this.requiereOrigen = requiereOrigen;
        this.requiereDestino = requiereDestino;
        this.tipoContrapartida = tipoContrapartida;
    }

    public abstract MovimientoFondo crear(
            UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
            CuentaContable contrapartida, SesionCaja sesionCaja,
            Usuario usuario, BigDecimal monto, String motivo
    );

    public boolean requiereContrapartida() {
        return tipoContrapartida != null;
    }

    public void validarExtremos(Long origenId, Long destinoId, Long contrapartidaId) {
        // Valida presencia o ausencia de origen
        if (requiereOrigen && origenId == null) {
            throw new IllegalArgumentException(this + " requiere una cuenta de origen");
        }
        if (!requiereOrigen && origenId != null) {
            throw new IllegalArgumentException(this + " no permite una cuenta de origen");
        }

        // Valida presencia o ausencia de destino
        if (requiereDestino && destinoId == null) {
            throw new IllegalArgumentException(this + " requiere una cuenta de destino");
        }
        if (!requiereDestino && destinoId != null) {
            throw new IllegalArgumentException(this + " no permite una cuenta de destino");
        }

        // Impide transferir al mismo fondo
        if (requiereOrigen && requiereDestino && origenId.equals(destinoId)) {
            throw new IllegalArgumentException("La cuenta de origen y destino deben ser distintas");
        }

        // Valida presencia o ausencia de contrapartida
        if (requiereContrapartida() && contrapartidaId == null) {
            throw new IllegalArgumentException(this + " requiere una cuenta contable de contrapartida");
        }
        if (!requiereContrapartida() && contrapartidaId != null) {
            throw new IllegalArgumentException(this + " no permite una cuenta contable de contrapartida");
        }
    }

    public void validarTipoContrapartida(TipoCuentaContable tipoActual) {
        // Compara el tipo solo si el movimiento lleva contrapartida
        if (requiereContrapartida() && tipoActual != tipoContrapartida) {
            throw new IllegalArgumentException(
                    this + " requiere una contrapartida de tipo " + tipoContrapartida
            );
        }
    }
}