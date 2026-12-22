package com.doulos.agora_pos.auditoria.dto;

import com.doulos.agora_pos.auditoria.entity.AuditoriaEvento;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;

import java.time.OffsetDateTime;
import java.util.Map;

public record AuditoriaEventoResponse(
        Long id,
        EntidadAuditada entidad,
        Long entidadId,
        AccionAuditoria accion,
        Long usuarioId,
        String usuarioEmail,
        OffsetDateTime fecha,
        Map<String, Object> datosAnteriores,
        Map<String, Object> datosNuevos
) {
    public static AuditoriaEventoResponse fromEntity(AuditoriaEvento e) {
        return new AuditoriaEventoResponse(
                e.getId(), e.getEntidad(), e.getEntidadId(), e.getAccion(),
                e.getUsuarioId(), e.getUsuarioEmail(), e.getFecha(),
                e.getDatosAnteriores(), e.getDatosNuevos()
        );
    }
}