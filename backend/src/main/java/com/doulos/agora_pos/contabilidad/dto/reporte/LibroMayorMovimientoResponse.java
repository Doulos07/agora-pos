package com.doulos.agora_pos.contabilidad.dto.reporte;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record LibroMayorMovimientoResponse(
        Long asientoId,
        OffsetDateTime fecha,
        String descripcion,
        BigDecimal debe,
        BigDecimal haber,
        BigDecimal saldoAcumulado
) {}