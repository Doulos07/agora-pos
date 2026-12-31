package com.doulos.agora_pos.caja.dto.movimientoFondo;

import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record MovimientoFondoRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "Se requiere tipo de movimiento")
        TipoMovimientoFondo tipo,

        Long cuentaFondoOrigenId,

        Long cuentaFondoDestinoId,

        Long cuentaContableContrapartidaId,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2, message = "El monto debe tener hasta 12 enteros y 2 decimales")
        BigDecimal monto,

        @NotBlank(message = "El motivo del movimiento es requerido")
        @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
        String motivo
) {
}