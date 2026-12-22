package com.doulos.agora_pos.caja.specification;

import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;

public final class SesionCajaSpecs {

    private SesionCajaSpecs() {}

    public static Specification<SesionCaja> porCaja(Long cajaId) {
        return (root, q, cb) -> cajaId == null ? cb.and() : cb.equal(root.get("caja").get("id"), cajaId);
    }

    public static Specification<SesionCaja> porEstado(EstadoCaja estado) {
        return (root, q, cb) -> estado == null ? cb.and() : cb.equal(root.get("estado"), estado);
    }

    public static Specification<SesionCaja> abiertaDesde(OffsetDateTime inicio) {
        return (root, q, cb) -> inicio == null ? cb.and() : cb.greaterThanOrEqualTo(root.get("fechaApertura"), inicio);
    }

    public static Specification<SesionCaja> abiertaAntesDe(OffsetDateTime finExclusivo) {
        return (root, q, cb) -> finExclusivo == null ? cb.and() : cb.lessThan(root.get("fechaApertura"), finExclusivo);
    }
}