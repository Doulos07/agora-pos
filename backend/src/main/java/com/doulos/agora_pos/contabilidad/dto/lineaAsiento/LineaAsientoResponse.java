package com.doulos.agora_pos.contabilidad.dto.lineaAsiento;

import com.doulos.agora_pos.contabilidad.entity.LineaAsiento;

import java.math.BigDecimal;

public record LineaAsientoResponse(
        Long id,
        Long cuentaContableId,
        String cuentaCodigo,
        String cuentaNombre,
        BigDecimal debe,
        BigDecimal haber
) {
    public static LineaAsientoResponse fromEntity(LineaAsiento linea) {
        return new LineaAsientoResponse(
                linea.getId(),
                linea.getCuentaContable().getId(),
                linea.getCuentaContable().getCodigo(),
                linea.getCuentaContable().getNombre(),
                linea.getDebe(),
                linea.getHaber()
        );
    }
}