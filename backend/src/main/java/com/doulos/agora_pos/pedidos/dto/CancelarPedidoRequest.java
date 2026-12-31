package com.doulos.agora_pos.pedidos.dto;

import jakarta.validation.constraints.Size;

public record CancelarPedidoRequest(
        @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
        String motivo
) {
}
