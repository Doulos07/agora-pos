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
@DiscriminatorValue("RETIRO")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RetiroFondo extends MovimientoSalidaFondo {

    public RetiroFondo(
            UUID idempotencyKey, CuentaFondo origen, CuentaContable contrapartida,
            SesionCaja sesionCaja, Usuario usuario, BigDecimal monto, String motivo
    ) {
        super(TipoMovimientoFondo.RETIRO, idempotencyKey, origen, contrapartida,
                TipoCuentaContable.PATRIMONIO_NETO, sesionCaja, usuario, monto, motivo);
    }
}