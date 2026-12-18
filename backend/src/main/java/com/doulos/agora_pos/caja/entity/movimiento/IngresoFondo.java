package com.doulos.agora_pos.caja.entity.movimiento;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@DiscriminatorValue("INGRESO")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IngresoFondo extends MovimientoEntradaFondo {

    public IngresoFondo(
            UUID idempotencyKey, CuentaFondo destino, CuentaContable contrapartida,
            SesionCaja sesionCaja, Usuario usuario, BigDecimal monto, String motivo
    ) {
        super(TipoMovimientoFondo.INGRESO, idempotencyKey, destino, contrapartida,
                TipoCuentaContable.INGRESO, sesionCaja, usuario, monto, motivo);
    }
}