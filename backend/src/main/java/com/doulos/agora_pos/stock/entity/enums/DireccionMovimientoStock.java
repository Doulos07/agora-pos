package com.doulos.agora_pos.stock.entity.enums;

import java.math.BigDecimal;

public enum DireccionMovimientoStock {
    ENTRADA {
        @Override
        public BigDecimal aplicarSigno(BigDecimal cantidad) {
            return cantidad;
        }
    },
    SALIDA {
        @Override
        public BigDecimal aplicarSigno(BigDecimal cantidad) {
            return cantidad.negate();
        }
    };

    public abstract BigDecimal aplicarSigno(BigDecimal cantidad);
}