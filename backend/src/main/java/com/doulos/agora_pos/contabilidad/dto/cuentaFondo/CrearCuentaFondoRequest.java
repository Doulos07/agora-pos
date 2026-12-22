package com.doulos.agora_pos.contabilidad.dto.cuentaFondo;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CrearCuentaFondoRequest(
        @NotNull(message = "Se requiere cuenta contable")
        @Positive(message = "El ID de la cuenta contable debe ser mayor a 0")
        Long cuentaContableId,

        @NotBlank(message = "Se requiere el nombre de la cuenta de fondo")
        @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
        String nombre,

        @NotNull(message = "Se requiere tipo de cuenta fondo")
        TipoCuentaFondo tipo
) {
}