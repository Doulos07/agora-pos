package com.doulos.agora_pos.contabilidad.domain;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;

@FunctionalInterface
public interface ResolutorCuentas {
    CuentaContable resolver(ConceptoContable concepto);
}