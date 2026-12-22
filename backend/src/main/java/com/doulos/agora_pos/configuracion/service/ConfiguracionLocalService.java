package com.doulos.agora_pos.configuracion.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.entity.ConfiguracionLocal;
import com.doulos.agora_pos.configuracion.repository.ConfiguracionLocalRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ConfiguracionLocalService {

    private static final Short CONFIG_ID = 1;
    private final ConfiguracionLocalRepository configuracionLocalRepository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public ConfiguracionLocalResponse obtenerConfiguracion() {
        return ConfiguracionLocalResponse.from(obtenerEntidad());
    }

    @Transactional
    public ConfiguracionLocalResponse actualizarConfiguracion(ConfiguracionLocalActualizarRequest dto) {
        ConfiguracionLocal config = obtenerEntidad();

        // Valida que sea un identificador IANA válido antes de convertir
        if (!ZoneId.getAvailableZoneIds().contains(dto.zonaHoraria())) {
            throw new IllegalArgumentException("Zona horaria inválida: " + dto.zonaHoraria());
        }

        Map<String, Object> datosViejos = snapshot(config);
        config.actualizarDatos(dto);

        auditoriaService.registrar(
                EntidadAuditada.CONFIGURACION_LOCAL,
                Long.valueOf(config.getId()),
                AccionAuditoria.ACTUALIZAR,
                datosViejos,
                snapshot(config)
        );

        return ConfiguracionLocalResponse.from(config);
    }

    @Transactional(readOnly = true)
    public boolean permiteStockNegativo() {
        return obtenerEntidad().isPermiteStockNegativo();
    }

    @Transactional(readOnly = true)
    public BigDecimal obtenerLimiteCreditoDefault() {
        return obtenerEntidad().getLimiteCreditoDefault();
    }

    @Transactional(readOnly = true)
    public ZoneId obtenerZonaHoraria() {
        return obtenerEntidad().getZonaHoraria();
    }

    private ConfiguracionLocal obtenerEntidad() {
        return configuracionLocalRepository.findById(CONFIG_ID)
                .orElseThrow(() -> new EntityNotFoundException("Configuración del local no inicializada"));
    }

    private Map<String, Object> snapshot(ConfiguracionLocal cfg) {
        return AuditoriaService.snapshot(
                "nombreFantasia", cfg.getNombreFantasia(),
                "razonSocial", cfg.getRazonSocial(),
                "cuit", cfg.getCuit(),
                "direccion", cfg.getDireccion(),
                "telefono", cfg.getTelefono(),
                "zonaHoraria", cfg.getZonaHoraria().getId(),
                "limiteCreditoDefault", cfg.getLimiteCreditoDefault(),
                "permiteStockNegativo", cfg.isPermiteStockNegativo()
        );
    }

}
