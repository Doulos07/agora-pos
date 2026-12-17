package com.doulos.agora_pos.caja.entity.enums;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import lombok.Getter;

@Getter
public enum TipoMovimientoFondo {
    TRANSFERENCIA(true, true, null),
    APORTE(false, true, TipoCuentaContable.PATRIMONIO_NETO),
    INGRESO(false, true, TipoCuentaContable.INGRESO),
    RETIRO(true, false, TipoCuentaContable.PATRIMONIO_NETO),
    GASTO(true, false, TipoCuentaContable.EGRESO);

    private final boolean requiereOrigen;
    private final boolean requiereDestino;
    private final TipoCuentaContable tipoContrapartida;

    TipoMovimientoFondo(boolean requiereOrigen, boolean requiereDestino, TipoCuentaContable tipoContrapartida) {
        this.requiereOrigen = requiereOrigen;
        this.requiereDestino = requiereDestino;
        this.tipoContrapartida = tipoContrapartida;
    }

    public boolean requiereContrapartida() {
        return tipoContrapartida != null;
    }

    public void validarExtremos(Long origenId, Long destinoId, Long contrapartidaId) {
        // Válida presencia o ausencia de origen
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