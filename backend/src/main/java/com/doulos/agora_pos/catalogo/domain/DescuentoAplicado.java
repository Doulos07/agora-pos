package com.doulos.agora_pos.catalogo.domain;

import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;

import java.math.BigDecimal;

public record DescuentoAplicado(
        Promocion promocion,
        BigDecimal descuentoMonto
) {}