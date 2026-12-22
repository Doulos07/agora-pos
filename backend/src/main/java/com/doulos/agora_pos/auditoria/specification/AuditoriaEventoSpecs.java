package com.doulos.agora_pos.auditoria.specification;

import com.doulos.agora_pos.auditoria.entity.AuditoriaEvento;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;

public final class AuditoriaEventoSpecs {

    private AuditoriaEventoSpecs() {}

    public static Specification<AuditoriaEvento> porEntidad(EntidadAuditada entidad) {
        return (root, q, cb) -> entidad == null ? cb.and() : cb.equal(root.get("entidad"), entidad);
    }

    public static Specification<AuditoriaEvento> porEntidadId(Long entidadId) {
        return (root, q, cb) -> entidadId == null ? cb.and() : cb.equal(root.get("entidadId"), entidadId);
    }

    public static Specification<AuditoriaEvento> porAccion(AccionAuditoria accion) {
        return (root, q, cb) -> accion == null ? cb.and() : cb.equal(root.get("accion"), accion);
    }

    public static Specification<AuditoriaEvento> porUsuario(Long usuarioId) {
        return (root, q, cb) -> usuarioId == null ? cb.and() : cb.equal(root.get("usuarioId"), usuarioId);
    }

    public static Specification<AuditoriaEvento> desde(OffsetDateTime inicio) {
        return (root, q, cb) -> inicio == null ? cb.and() : cb.greaterThanOrEqualTo(root.get("fecha"), inicio);
    }

    public static Specification<AuditoriaEvento> antesDe(OffsetDateTime finExclusivo) {
        return (root, q, cb) -> finExclusivo == null ? cb.and() : cb.lessThan(root.get("fecha"), finExclusivo);
    }
}