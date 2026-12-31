package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CrearVentaRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "La sesión de caja es obligatoria")
        Long sesionCajaId,

        Long clienteId,

        Long pedidoId,

        @NotEmpty(message = "La venta debe tener al menos un ítem")
        List<@NotNull @Valid CrearVentaItemRequest> items,

        @NotEmpty(message = "La venta debe tener al menos un medio de pago")
        List<@NotNull @Valid CrearVentaPagoRequest> pagos
) {
    public CrearVentaRequest(
            UUID idempotencyKey,
            Long sesionCajaId,
            Long clienteId,
            List<CrearVentaItemRequest> items,
            List<CrearVentaPagoRequest> pagos
    ) {
        this(idempotencyKey, sesionCajaId, clienteId, null, items, pagos);
    }
}