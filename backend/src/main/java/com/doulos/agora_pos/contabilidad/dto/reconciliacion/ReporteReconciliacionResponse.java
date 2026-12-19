package com.doulos.agora_pos.contabilidad.dto.reconciliacion;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;

import java.time.OffsetDateTime;
import java.util.List;

public record ReporteReconciliacionResponse(
        OffsetDateTime ejecutadoEn,
        boolean consistente,
        int totalDiscrepancias,
        List<DiscrepanciaCache> discrepancias
) {
    public static ReporteReconciliacionResponse de(OffsetDateTime ejecutadoEn, List<DiscrepanciaCache> discrepancias) {
        return new ReporteReconciliacionResponse(
                ejecutadoEn,
                discrepancias.isEmpty(),
                discrepancias.size(),
                List.copyOf(discrepancias)
        );
    }
}