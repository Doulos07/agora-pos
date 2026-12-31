// AnularVentaRequest.java
package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnularVentaRequest(
        @NotBlank(message = "El motivo de anulación es obligatorio")
        @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
        String motivo,

        // RN-VEN-12: fondo alternativo opcional si la sesión original de efectivo ya cerró
        Long cuentaFondoReversaId
) {}