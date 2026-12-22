package com.doulos.agora_pos.compras.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CrearCompraRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "El proveedor es obligatorio")
        Long proveedorId,

        @Size(max = 100)
        String nroComprobante,

        @NotEmpty(message = "La compra debe tener al menos un ítem")
        List<@NotNull @Valid CrearCompraItemRequest> items
) {}