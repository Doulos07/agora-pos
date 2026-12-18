package com.doulos.agora_pos.catalogo.domain;

import com.doulos.agora_pos.catalogo.entity.Producto;

import java.math.BigDecimal;

public record ItemEvaluacionPromocion(
        int indice,
        Producto producto,
        BigDecimal precioUnitario,
        BigDecimal cantidad
) {}