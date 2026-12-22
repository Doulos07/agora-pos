package com.doulos.agora_pos.contabilidad.dto.cuentaFondo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CuentaFondoActualizarRequest (
    @NotBlank(message = "Se requiere el nombre de la cuenta de fondo")
    @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
    String nombre
){ }
