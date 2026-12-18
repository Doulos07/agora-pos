package com.doulos.agora_pos.compras.dto;

import jakarta.validation.constraints.NotBlank;

public record AnularCompraRequest(
        @NotBlank(message = "El motivo de anulación es obligatorio")
        String motivo
) {}