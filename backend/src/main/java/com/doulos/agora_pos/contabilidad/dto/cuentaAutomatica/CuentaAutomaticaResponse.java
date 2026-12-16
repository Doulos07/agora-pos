package com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica;

import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;

public record CuentaAutomaticaResponse(
        ConceptoContable concepto,
        Long cuentaContableId,
        String cuentaCodigo,
        String cuentaNombre
) {
    public static CuentaAutomaticaResponse fromEntity(CuentaAutomatica entity) {
        CuentaContable c = entity.getCuentaContable();
        return new CuentaAutomaticaResponse(
                entity.getConcepto(),
                c.getId(),
                c.getCodigo(),
                c.getNombre()
        );
    }

    // Para conceptos obligatorios aún no asignados en BD
    public static CuentaAutomaticaResponse sinAsignar(ConceptoContable concepto) {
        return new CuentaAutomaticaResponse(concepto, null, null, null);
    }
}