package com.doulos.agora_pos.caja.dto.medioPago;

import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;

import java.math.BigDecimal;

public record MedioPagoResponse(
        Long id,
        String nombre,
        FormaPago formaPago,
        Long cuentaFondoId,
        String cuentaFondoNombre,
        boolean esCuentaCorriente,
        boolean usaFondoCaja,
        BigDecimal recargoPorcentaje,
        BigDecimal descuentoPorcentaje,
        boolean activo
) {
    public static MedioPagoResponse fromEntity(MedioPago mp) {
        CuentaFondo fondo = mp.getCuentaFondo();
        return new MedioPagoResponse(
                mp.getId(),
                mp.getNombre(),
                mp.getFormaPago(),
                fondo != null ? fondo.getId() : null,
                fondo != null ? fondo.getNombre() : null,
                mp.isEsCuentaCorriente(),
                mp.isUsaFondoCaja(),
                mp.getRecargoPorcentaje(),
                mp.getDescuentoPorcentaje(),
                mp.isActivo()
        );
    }
}