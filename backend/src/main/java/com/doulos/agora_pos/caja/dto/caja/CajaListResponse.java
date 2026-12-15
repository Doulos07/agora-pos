package com.doulos.agora_pos.caja.dto.caja;

import com.doulos.agora_pos.caja.entity.Caja;

public record CajaListResponse(
        Long id,
        String nombre,
        String ubicacion,
        boolean activo
) {

    public static CajaListResponse fromEntity (Caja caja) {
        return new CajaListResponse(
                caja.getId(),
                caja.getNombre(),
                caja.getUbicacion(),
                caja.isActivo()
        );
    }
}
