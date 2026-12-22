package com.doulos.agora_pos.catalogo.dto.promocion;

import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record CrearPromocionRequest(
        @NotBlank(message = "El nombre de la promoción es obligatorio")
        @Size(max = 255)
        String nombre,

        @NotNull(message = "El tipo de promoción es obligatorio")
        TipoPromocion tipo,

        @DecimalMin(value = "0.01")
        @DecimalMax(value = "100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal porcentajeDescuento,

        @Positive
        Integer cantidadRequerida,

        @Positive
        Integer cantidadPaga,

        @Positive
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioPromocional,

        Long categoriaId,

        Long rubroId,

        OffsetDateTime fechaInicio,

        OffsetDateTime fechaFin,

        List<@NotNull @Valid PromocionProductoItemRequest> productos
) {}