// AnularVentaRequest.java
package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.constraints.NotBlank;

public record AnularVentaRequest(
        @NotBlank(message = "El motivo de anulación es obligatorio")
        String motivo,

        // RN-VEN-12: fondo alternativo opcional si la sesión original de efectivo ya cerró
        Long cuentaFondoReversaId
) {}