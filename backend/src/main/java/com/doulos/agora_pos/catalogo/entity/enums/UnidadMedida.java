package com.doulos.agora_pos.catalogo.entity.enums;

import java.math.BigDecimal;

public enum UnidadMedida {
    UNIDAD(0),
    KG(3),
    LITRO(3);

    private final int maxDecimales;

    UnidadMedida(int maxDecimales) {
        this.maxDecimales = maxDecimales;
    }

    public void validarCantidad(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }
        // stripTrailingZeros permite aceptar 2.000 como entero para UNIDAD
        int decimales = Math.max(0, cantidad.stripTrailingZeros().scale());
        if (decimales > maxDecimales) {
            String detalle = (maxDecimales == 0)
                    ? "solo admite cantidades enteras"
                    : "admite como máximo " + maxDecimales + " decimales";
            throw new IllegalArgumentException("La unidad " + this + " " + detalle);
        }
    }
}