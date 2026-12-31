package com.doulos.agora_pos.clientes.dto.cobro;

import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record RegistrarCobroClienteRequest(
        @NotNull(message = "La clave de idempotencia es obligatoria")
        UUID idempotencyKey,

        @NotNull(message = "El cliente es obligatorio")
        Long clienteId,

        @NotNull(message = "La cuenta de fondo es obligatoria")
        Long cuentaFondoId,

        @NotNull(message = "La forma de pago es obligatoria")
        FormaPago formaPago,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2)
        BigDecimal monto,

        @Size(max = 200)
        String comprobantePago,

        @Size(max = 500, message = "La observación no puede superar los 500 caracteres")
        String observacion
) {}