package com.doulos.agora_pos.ventas.dto.venta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SimularVentaRequest(
        @NotEmpty(message = "La simulación debe tener al menos un ítem")
        List<@NotNull @Valid CrearVentaItemRequest> items,

        // Opcional: si se omite o viene vacío, calcula ítems y promociones sin ajustes de pago
        List<@NotNull @Valid CrearVentaPagoRequest> pagos
) {}