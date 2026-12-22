package com.doulos.agora_pos.ventas.dto.reporte;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LiquidacionRubrosResponse(
        LocalDate desde,
        LocalDate hasta,
        String zonaHoraria,
        BigDecimal totalVentasBrutas,
        BigDecimal totalDevoluciones,
        BigDecimal totalVentasNetas,
        BigDecimal totalCmvNeto,
        BigDecimal totalMargenBruto,
        List<LiquidacionRubroItemResponse> rubros
) {}