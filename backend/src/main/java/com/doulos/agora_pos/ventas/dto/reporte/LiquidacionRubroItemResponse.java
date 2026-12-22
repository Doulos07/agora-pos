package com.doulos.agora_pos.ventas.dto.reporte;

import java.math.BigDecimal;

public record LiquidacionRubroItemResponse(
        Long rubroId,
        String rubroNombre,
        BigDecimal ventasBrutas,
        BigDecimal devoluciones,
        BigDecimal ventasNetas,
        BigDecimal cmvNeto,
        BigDecimal margenBruto
) {
    public static LiquidacionRubroItemResponse de(
            Long rubroId, String rubroNombre,
            BigDecimal ventasBrutas, BigDecimal devoluciones, BigDecimal cmvNeto
    ) {
        BigDecimal ventasNetas = ventasBrutas.subtract(devoluciones);
        BigDecimal margenBruto = ventasNetas.subtract(cmvNeto);
        return new LiquidacionRubroItemResponse(
                rubroId, rubroNombre, ventasBrutas, devoluciones, ventasNetas, cmvNeto, margenBruto
        );
    }
}