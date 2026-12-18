package com.doulos.agora_pos.caja.entity.movimiento;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import jakarta.persistence.MappedSuperclass;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class MovimientoSalidaFondo extends MovimientoFondo {

    protected MovimientoSalidaFondo(
            TipoMovimientoFondo tipo, UUID idempotencyKey, CuentaFondo origen,
            CuentaContable contrapartida, TipoCuentaContable tipoEsperado,
            SesionCaja sesionCaja, Usuario usuario, BigDecimal monto, String motivo
    ) {
        super(tipo, idempotencyKey, sesionCaja, usuario, monto, motivo);
        Objects.requireNonNull(origen, tipo + " requiere cuenta de origen");
        Objects.requireNonNull(contrapartida, tipo + " requiere contrapartida");
        contrapartida.validarOperable();
        contrapartida.validarTipo(tipoEsperado);
        this.cuentaFondoOrigen = origen;
        this.cuentaContableContrapartida = contrapartida;
    }

    @Override
    public void aplicarSaldos() {
        this.cuentaFondoOrigen.debitar(getMonto());
    }

    @Override
    protected CuentaContable cuentaDebe() {
        return this.cuentaContableContrapartida;
    }

    @Override
    protected CuentaContable cuentaHaber() {
        return this.cuentaFondoOrigen.getCuentaContable();
    }
}