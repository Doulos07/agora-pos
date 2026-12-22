package com.doulos.agora_pos.contabilidad.entity.enums;

import java.math.BigDecimal;

public enum TipoCuentaContable {
    ACTIVO,
    PASIVO,
    PATRIMONIO_NETO,
    INGRESO,
    EGRESO;

    public BigDecimal calcularSaldo(BigDecimal debe, BigDecimal haber) {
        // ACTIVO y EGRESO son de naturaleza deudora; el resto acreedora
        return (this == ACTIVO || this == EGRESO) ? debe.subtract(haber) : haber.subtract(debe);
    }
}
