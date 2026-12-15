package com.doulos.agora_pos.caja.dto.sesionCaja;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CrearSesionCajaRequest(
        @NotNull(message = "La caja es obligatoria")
        Long cajaId,

        // RN-CAJ-04: resguardo defensivo contra montos negativos
        @NotNull(message = "El monto inicial es obligatorio")
        @PositiveOrZero(message = "El monto inicial no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "Formato de monto inválido")
        BigDecimal montoInicial
) {
}