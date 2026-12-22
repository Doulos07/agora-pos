package com.doulos.agora_pos.contabilidad.dto.reporte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BalanceSumasSaldosResponse(
        LocalDate desde,
        LocalDate hasta,
        String zonaHoraria,
        BigDecimal totalSumaDebe,
        BigDecimal totalSumaHaber,
        BigDecimal totalSaldoDeudor,
        BigDecimal totalSaldoAcreedor,
        List<SumaSaldoItemResponse> cuentas
) {}