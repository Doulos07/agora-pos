package com.doulos.agora_pos.contabilidad.specification;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import org.springframework.data.jpa.domain.Specification;

public class CuentaContableSpecs {
    public static Specification<CuentaContable> tieneTipo(TipoCuentaContable tipo) {
        return (root, q, cb) -> tipo == null ? cb.and() : cb.equal(root.get("tipo"), tipo);
    }

    public static Specification<CuentaContable> esImputable(Boolean imputable) {
        return (root, q, cb) -> imputable == null ? cb.and() : cb.equal(root.get("imputable"), imputable);
    }

    public static Specification<CuentaContable> estaActiva(Boolean activo) {
        return (root, q, cb) -> activo == null ? cb.and() : cb.equal(root.get("activo"), activo);
    }
}