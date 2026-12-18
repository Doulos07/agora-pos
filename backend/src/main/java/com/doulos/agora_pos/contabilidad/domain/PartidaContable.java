package com.doulos.agora_pos.contabilidad.domain;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record PartidaContable(
        CuentaContable cuenta,
        BigDecimal debe,
        BigDecimal haber
) {
    public PartidaContable {
        Objects.requireNonNull(cuenta, "La cuenta contable es obligatoria");
        Objects.requireNonNull(debe, "El importe al debe es obligatorio");
        Objects.requireNonNull(haber, "El importe al haber es obligatorio");

        cuenta.validarOperable();
        debe = debe.setScale(2, RoundingMode.HALF_UP);
        haber = haber.setScale(2, RoundingMode.HALF_UP);

        // Exige monto > 0 solo en debe o solo en haber (RN-CON-04)
        boolean soloDebe = debe.compareTo(BigDecimal.ZERO) > 0 && haber.compareTo(BigDecimal.ZERO) == 0;
        boolean soloHaber = haber.compareTo(BigDecimal.ZERO) > 0 && debe.compareTo(BigDecimal.ZERO) == 0;
        if (!soloDebe && !soloHaber) {
            throw new IllegalArgumentException("Cada línea debe tener importe mayor a 0 solo en debe o solo en haber");
        }
    }

    public static PartidaContable debe(CuentaContable cuenta, BigDecimal monto) {
        return new PartidaContable(cuenta, monto, BigDecimal.ZERO);
    }

    public static PartidaContable haber(CuentaContable cuenta, BigDecimal monto) {
        return new PartidaContable(cuenta, BigDecimal.ZERO, monto);
    }
}