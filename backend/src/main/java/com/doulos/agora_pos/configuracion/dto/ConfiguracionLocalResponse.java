package com.doulos.agora_pos.configuracion.dto;

import com.doulos.agora_pos.configuracion.entity.ConfiguracionLocal;

import java.math.BigDecimal;

public record ConfiguracionLocalResponse(
        Short id,
        String nombreFantasia,
        String razonSocial,
        String cuit,
        String direccion,
        String zonaHoraria,
        String telefono,
        BigDecimal limiteCreditoDefault,
        boolean permiteStockNegativo
) {

    public static ConfiguracionLocalResponse from (ConfiguracionLocal c){
        return new ConfiguracionLocalResponse(
                c.getId(),
                c.getNombreFantasia(),
                c.getRazonSocial(),
                c.getCuit(),
                c.getDireccion(),
                c.getTelefono(),
                c.getZonaHoraria().getId(),
                c.getLimiteCreditoDefault(),
                c.isPermiteStockNegativo()
        );
    }
}
