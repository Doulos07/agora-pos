package com.doulos.agora_pos.contabilidad.dto.reporte;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record SumaSaldoItemResponse(
        Long cuentaContableId,
        String codigo,
        String nombre,
        TipoCuentaContable tipo,
        BigDecimal sumaDebe,
        BigDecimal sumaHaber,
        BigDecimal saldoDeudor,
        BigDecimal saldoAcreedor
) {
    public static SumaSaldoItemResponse de(
            Long cuentaContableId, String codigo, String nombre,
            TipoCuentaContable tipo, BigDecimal sumaDebe, BigDecimal sumaHaber
    ) {
        BigDecimal cero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal neto = sumaDebe.subtract(sumaHaber);
        BigDecimal deudor = neto.compareTo(BigDecimal.ZERO) > 0 ? neto : cero;
        BigDecimal acreedor = neto.compareTo(BigDecimal.ZERO) < 0 ? neto.abs() : cero;
        return new SumaSaldoItemResponse(
                cuentaContableId, codigo, nombre, tipo, sumaDebe, sumaHaber, deudor, acreedor
        );
    }
}