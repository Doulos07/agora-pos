package com.doulos.agora_pos.pedidos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CrearPedidoRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "El cliente es obligatorio")
        Long clienteId,

        @Size(max = 1000, message = "La nota no puede superar los 1000 caracteres")
        String nota,

        @NotEmpty(message = "El pedido debe incluir al menos un producto")
        List<@NotNull @Valid CrearPedidoItemRequest> items
) {
}
