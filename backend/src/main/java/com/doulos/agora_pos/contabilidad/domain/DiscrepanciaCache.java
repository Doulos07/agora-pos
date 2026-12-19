package com.doulos.agora_pos.contabilidad.domain;

import java.math.BigDecimal;

public record DiscrepanciaCache(
        TipoCacheReconciliacion tipo,
        Long entidadId,
        String descripcion,
        BigDecimal valorCache,
        BigDecimal valorCalculado,
        BigDecimal diferencia
) {
    public static DiscrepanciaCache de(
            TipoCacheReconciliacion tipo,
            Long entidadId,
            String descripcion,
            BigDecimal valorCache,
            BigDecimal valorCalculado
    ) {
        return new DiscrepanciaCache(
                tipo,
                entidadId,
                descripcion,
                valorCache,
                valorCalculado,
                valorCache.subtract(valorCalculado)
        );
    }
}