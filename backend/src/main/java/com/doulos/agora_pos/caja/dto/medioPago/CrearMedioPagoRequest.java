package com.doulos.agora_pos.caja.dto.medioPago;

import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CrearMedioPagoRequest(
        @NotBlank(message = "El nombre del medio de pago es obligatorio")
        @Size(max = 255)
        String nombre,

        FormaPago formaPago,

        Long cuentaFondoId,

        boolean esCuentaCorriente,

        boolean usaFondoCaja,

        @DecimalMin(value = "0.00", message = "El recargo no puede ser negativo")
        @Digits(integer = 3, fraction = 2)
        BigDecimal recargoPorcentaje,

        @DecimalMin(value = "0.00", message = "El descuento no puede ser negativo")
        @DecimalMax(value = "99.99", message = "El descuento debe ser menor al 100%")
        @Digits(integer = 3, fraction = 2)
        BigDecimal descuentoPorcentaje
) {
}