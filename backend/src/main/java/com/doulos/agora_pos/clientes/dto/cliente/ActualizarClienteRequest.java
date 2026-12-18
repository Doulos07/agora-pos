package com.doulos.agora_pos.clientes.dto.cliente;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ActualizarClienteRequest(
        @NotBlank(message = "El DNI es obligatorio")
        @Size(max = 20)
        String dni,

        @NotBlank(message = "El nombre completo es obligatorio")
        String nombreCompleto,

        @Size(max = 50)
        String telefono,

        @Size(max = 50)
        String telefonoOpcional,

        @NotNull(message = "El límite de crédito es obligatorio")
        @PositiveOrZero(message = "El límite de crédito no puede ser negativo")
        @Digits(integer = 12, fraction = 2)
        BigDecimal limiteCredito
) {}