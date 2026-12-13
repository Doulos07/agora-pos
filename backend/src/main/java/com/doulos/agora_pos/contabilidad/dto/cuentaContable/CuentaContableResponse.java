package com.doulos.agora_pos.contabilidad.dto.cuentaContable;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;

public record CuentaContableResponse(

        Long id,
        Long padreId,
        String codigo,
        String nombre,
        TipoCuentaContable tipo,
        boolean inputabilidad,
        boolean activo
) {

    public static CuentaContableResponse fromEntity(CuentaContable c){
        return new CuentaContableResponse(
                c.getId(),
                c.getPadre() != null ? c.getPadre().getId() : null,
                c.getCodigo(),
                c.getNombre(),
                c.getTipo(),
                c.isImputable(),
                c.isActivo()
        );
    }
}
