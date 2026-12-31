package com.doulos.agora_pos.ventas.dto.devolucion;

import com.doulos.agora_pos.ventas.entity.enums.MotivoDevolucionCategoria;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CrearDevolucionRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "La venta es obligatoria")
        Long ventaId,

        @NotNull(message = "La sesión de caja es obligatoria")
        Long sesionCajaId,

        @NotNull(message = "El medio de pago de reintegro es obligatorio")
        Long medioPagoId,

        MotivoDevolucionCategoria motivoCategoria,

        @NotBlank(message = "El motivo de la devolución es obligatorio")
        @Size(max = 500, message = "El motivo no puede superar los 500 caracteres")
        String motivo,

        @NotEmpty(message = "La devolución debe tener al menos un ítem")
        List<@NotNull @Valid CrearDevolucionItemRequest> items
) {
    public CrearDevolucionRequest(
            UUID idempotencyKey, Long ventaId, Long sesionCajaId,
            Long medioPagoId, String motivo,
            List<CrearDevolucionItemRequest> items
    ) {
        this(idempotencyKey, ventaId, sesionCajaId, medioPagoId, MotivoDevolucionCategoria.OTRO, motivo, items);
    }
}