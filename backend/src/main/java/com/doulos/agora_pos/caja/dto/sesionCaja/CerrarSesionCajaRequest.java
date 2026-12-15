package com.doulos.agora_pos.caja.dto.sesionCaja;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CerrarSesionCajaRequest(
        @NotNull(message = "El efectivo declarado es obligatorio")
        @PositiveOrZero(message = "El efectivo declarado no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "Formato de monto inválido")
        BigDecimal efectivoDeclarado
) {
}