package com.doulos.agora_pos.auditoria.service;

import com.doulos.agora_pos.auditoria.dto.AuditoriaEventoResponse;
import com.doulos.agora_pos.auditoria.entity.AuditoriaEvento;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.repository.AuditoriaEventoRepository;
import com.doulos.agora_pos.auditoria.specification.AuditoriaEventoSpecs;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuditoriaConsultaService {

    private final AuditoriaEventoRepository repository;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public Page<AuditoriaEventoResponse> buscar(
            EntidadAuditada entidad,
            Long entidadId,
            AccionAuditoria accion,
            Long usuarioId,
            LocalDate desde,
            LocalDate hasta,
            Pageable pageable
    ) {
        if (desde != null && hasta != null) {
            if (desde.isAfter(hasta)) {
                throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
            }
            if (ChronoUnit.DAYS.between(desde, hasta) > RangoFechasValidator.MAX_RANGO_DIAS) {
                throw new IllegalArgumentException(
                        "El rango de fechas no puede superar los " + RangoFechasValidator.MAX_RANGO_DIAS + " días"
                );
            }
        }

        OffsetDateTime inicio = null;
        OffsetDateTime finExclusivo = null;
        if (desde != null || hasta != null) {
            ZoneId zona = configuracionLocalService.obtenerZonaHoraria();
            if (desde != null) inicio = desde.atStartOfDay(zona).toOffsetDateTime();
            if (hasta != null) finExclusivo = hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
        }

        Specification<AuditoriaEvento> spec = AuditoriaEventoSpecs.porEntidad(entidad)
                .and(AuditoriaEventoSpecs.porEntidadId(entidadId))
                .and(AuditoriaEventoSpecs.porAccion(accion))
                .and(AuditoriaEventoSpecs.porUsuario(usuarioId))
                .and(AuditoriaEventoSpecs.desde(inicio))
                .and(AuditoriaEventoSpecs.antesDe(finExclusivo));

        return repository.findAll(spec, pageable).map(AuditoriaEventoResponse::fromEntity);
    }
}