package com.doulos.agora_pos.caja.entity.movimiento;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@DiscriminatorValue("TRANSFERENCIA")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransferenciaFondo extends MovimientoFondo {

    public TransferenciaFondo(
            UUID idempotencyKey, CuentaFondo origen, CuentaFondo destino,
            SesionCaja sesionCaja, Usuario usuario, BigDecimal monto, String motivo
    ) {
        super(TipoMovimientoFondo.TRANSFERENCIA, idempotencyKey, sesionCaja, usuario, monto, motivo);
        Objects.requireNonNull(origen, "La transferencia requiere cuenta de origen");
        Objects.requireNonNull(destino, "La transferencia requiere cuenta de destino");
        if (origen == destino || (origen.getId() != null && origen.getId().equals(destino.getId()))) {
            throw new IllegalArgumentException("La cuenta de origen y destino deben ser distintas");
        }
        this.cuentaFondoOrigen = origen;
        this.cuentaFondoDestino = destino;
    }

    @Override
    public void aplicarSaldos() {
        this.cuentaFondoOrigen.debitar(getMonto());
        this.cuentaFondoDestino.acreditar(getMonto());
    }

    @Override
    protected CuentaContable cuentaDebe() {
        return this.cuentaFondoDestino.getCuentaContable();
    }

    @Override
    protected CuentaContable cuentaHaber() {
        return this.cuentaFondoOrigen.getCuentaContable();
    }
}
