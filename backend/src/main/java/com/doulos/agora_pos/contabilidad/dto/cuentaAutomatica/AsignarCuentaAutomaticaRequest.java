package com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica;

import jakarta.validation.constraints.NotNull;

public record AsignarCuentaAutomaticaRequest(
        @NotNull(message = "El ID de la cuenta contable es obligatorio")
        Long cuentaContableId
) {
}
