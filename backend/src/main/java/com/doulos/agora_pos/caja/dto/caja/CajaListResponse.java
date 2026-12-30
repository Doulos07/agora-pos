package com.doulos.agora_pos.caja.dto.caja;

import com.doulos.agora_pos.caja.entity.Caja;

import java.math.BigDecimal;

public record CajaListResponse(
        Long id,
        String nombre,
        String ubicacion,
        boolean activo,
        Long cuentaFondoId,
        BigDecimal saldoActual
) {

    public static CajaListResponse fromEntity (Caja caja) {
        return new CajaListResponse(
                caja.getId(),
                caja.getNombre(),
                caja.getUbicacion(),
                caja.isActivo(),
                caja.getCuentaFondo().getId(),
                caja.getCuentaFondo().getSaldoActual()
        );
    }

    public CajaListResponse sinSaldo() {
        return new CajaListResponse(id, nombre, ubicacion, activo, cuentaFondoId, null);
    }
}
