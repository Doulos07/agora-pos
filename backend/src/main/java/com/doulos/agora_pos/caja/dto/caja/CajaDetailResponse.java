package com.doulos.agora_pos.caja.dto.caja;

import com.doulos.agora_pos.caja.entity.Caja;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CajaDetailResponse(
    Long id,
    String nombre,
    String ubicacion,
    boolean activo,
    Long cuentaFondoId,
    BigDecimal saldoActual,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadoEn
) {

    public static CajaDetailResponse fromEntity (Caja c) {
        return new CajaDetailResponse(
                c.getId(),
                c.getNombre(),
                c.getUbicacion(),
                c.isActivo(),
                c.getCuentaFondo().getId(),
                c.getCuentaFondo().getSaldoActual(),
                c.getCreadoEn(),
                c.getActualizadoEn()
        );
    }

    public CajaDetailResponse sinSaldo() {
        return new CajaDetailResponse(
                id,
                nombre,
                ubicacion,
                activo,
                cuentaFondoId,
                null,
                creadoEn,
                actualizadoEn
        );
    }
}
