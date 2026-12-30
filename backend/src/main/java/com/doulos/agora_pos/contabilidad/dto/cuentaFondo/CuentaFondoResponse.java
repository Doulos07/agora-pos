package com.doulos.agora_pos.contabilidad.dto.cuentaFondo;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;

import java.math.BigDecimal;

public record CuentaFondoResponse(
        Long id,
        Long cuentaContableId,
        String nombre,
        TipoCuentaFondo tipo,
        BigDecimal saldoActual,
        boolean activo
) {

    public static CuentaFondoResponse fromEntity(CuentaFondo c) {
        return new CuentaFondoResponse(
                c.getId(),
                c.getCuentaContable().getId(),
                c.getNombre(),
                c.getTipo(),
                c.getSaldoActual(),
                c.isActivo()
        );
    }

    public CuentaFondoResponse sinSaldo() {
        return new CuentaFondoResponse(id, cuentaContableId, nombre, tipo, null, activo);
    }
}
