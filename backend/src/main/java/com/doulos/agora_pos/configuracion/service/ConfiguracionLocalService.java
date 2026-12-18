package com.doulos.agora_pos.configuracion.service;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizar;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.entity.ConfiguracionLocal;
import com.doulos.agora_pos.configuracion.repository.ConfiguracionLocalRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class ConfiguracionLocalService {

    private static final Short CONFIG_ID = 1;
    private final ConfiguracionLocalRepository configuracionLocalRepository;

    @Transactional(readOnly = true)
    public ConfiguracionLocalResponse obtenerConfiguracion() {
        ConfiguracionLocal config = configuracionLocalRepository.findById(CONFIG_ID)
                .orElseThrow(() -> new EntityNotFoundException("Configuración del local no inicializada"));

        return ConfiguracionLocalResponse.from(config);
    }

    @Transactional
    public ConfiguracionLocalResponse actualizarConfiguracion(ConfiguracionLocalActualizar dto) {
        ConfiguracionLocal config = configuracionLocalRepository.findById(CONFIG_ID)
                .orElseThrow(() -> new EntityNotFoundException("Configuración del local no inicializada"));

        // Válida que sea un identificador IANA válido antes de convertir
        if (!ZoneId.getAvailableZoneIds().contains(dto.zonaHoraria())) {
            throw new IllegalArgumentException("Zona horaria inválida: " + dto.zonaHoraria());
        }

        config.actualizarDatos(dto);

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

    private ConfiguracionLocal obtenerEntidad() {
        return configuracionLocalRepository.findById(CONFIG_ID)
                .orElseThrow(() -> new EntityNotFoundException("Configuración del local no inicializada"));
    }
}
