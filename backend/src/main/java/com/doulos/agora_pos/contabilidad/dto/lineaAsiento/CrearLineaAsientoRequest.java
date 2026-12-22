package com.doulos.agora_pos.contabilidad.dto.lineaAsiento;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CrearLineaAsientoRequest(
        @NotNull(message = "La cuenta contable es obligatoria")
        @Positive(message = "El identificador de la cuenta contable debe ser válido")
        Long cuentaContableId,

        @NotNull(message = "El importe al debe es obligatorio (use 0 si corresponde al haber)")
        @PositiveOrZero(message = "El importe al debe no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El debe debe tener hasta 12 enteros y 2 decimales")
        BigDecimal debe,

        @NotNull(message = "El importe al haber es obligatorio (use 0 si corresponde al debe)")
        @PositiveOrZero(message = "El importe al haber no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El haber debe tener hasta 12 enteros y 2 decimales")
        BigDecimal haber
) {}