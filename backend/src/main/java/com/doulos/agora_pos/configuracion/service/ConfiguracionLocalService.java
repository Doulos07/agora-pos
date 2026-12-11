package com.doulos.agora_pos.configuracion.service;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizar;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.entity.ConfiguracionLocal;
import com.doulos.agora_pos.configuracion.repository.ConfiguracionLocalRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        ConfiguracionLocal config = configuracionLocalRepository.findById((short) 1)
                .orElseThrow(() -> new EntityNotFoundException("Configuración del local no inicializada"));

        config.actualizarDatos(dto);

        return ConfiguracionLocalResponse.from(config);
    }
}
