package com.doulos.agora_pos.contabilidad.dto.reporte;

import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LibroDiarioResponse(
        LocalDate desde,
        LocalDate hasta,
        String zonaHoraria,
        BigDecimal totalDebe,
        BigDecimal totalHaber,
        List<AsientoContableDetailResponse> asientos
) {}