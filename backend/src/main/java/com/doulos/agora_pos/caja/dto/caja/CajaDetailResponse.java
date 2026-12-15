package com.doulos.agora_pos.caja.dto.caja;

import com.doulos.agora_pos.caja.entity.Caja;

import java.time.OffsetDateTime;

public record CajaDetailResponse(
    Long id,
    String nombre,
    String ubicacion,
    boolean activo,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadoEn
) {

    public static CajaDetailResponse fromEntity (Caja c) {
        return new CajaDetailResponse(
                c.getId(),
                c.getNombre(),
                c.getUbicacion(),
                c.isActivo(),
                c.getCreadoEn(),
                c.getActualizadoEn()
        );
    }
}
