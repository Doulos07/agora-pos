package com.doulos.agora_pos.auth.dto.usuario;

import jakarta.validation.constraints.Pattern;

/**
 * Si {@code pin} es nulo o vacío, se elimina el PIN del usuario; caso contrario
 * debe contener entre 4 y 6 dígitos numéricos.
 */
public record EstablecerPinRequest(
        @Pattern(regexp = "^$|^\\d{4,6}$", message = "El PIN debe tener entre 4 y 6 dígitos")
        String pin
) {}
