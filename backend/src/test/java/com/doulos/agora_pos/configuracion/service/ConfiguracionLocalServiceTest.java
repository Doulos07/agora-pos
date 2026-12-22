package com.doulos.agora_pos.configuracion.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.entity.ConfiguracionLocal;
import com.doulos.agora_pos.configuracion.repository.ConfiguracionLocalRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfiguracionLocalServiceTest {

    @Mock
    private ConfiguracionLocalRepository repository;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private ConfiguracionLocalService service;

    private ConfiguracionLocal config;

    @BeforeEach
    void setUp() {
        config = ConfiguracionLocal.builder()
                .id((short) 1)
                .nombreFantasia("Ágora Supermercado")
                .razonSocial("Ágora SRL")
                .cuit("30710000008")
                .direccion("Calle 7 1234")
                .telefono("2214000000")
                .zonaHoraria(ZoneId.of("America/Argentina/Buenos_Aires"))
                .limiteCreditoDefault(new BigDecimal("10000.00"))
                .permiteStockNegativo(true)
                .build();
    }

    @Test
    @DisplayName("obtenerConfiguracion y getters internos: devuelven datos cuando existe ID 1 y 404 si falta")
    void obtener_existenteEInexistente() {
        when(repository.findById((short) 1)).thenReturn(Optional.of(config));

        ConfiguracionLocalResponse res = service.obtenerConfiguracion();
        assertEquals("Ágora Supermercado", res.nombreFantasia());
        assertEquals("America/Argentina/Buenos_Aires", res.zonaHoraria());
        assertTrue(service.permiteStockNegativo());
        assertEquals(new BigDecimal("10000.00"), service.obtenerLimiteCreditoDefault());

        when(repository.findById((short) 1)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.obtenerConfiguracion());
        assertThrows(EntityNotFoundException.class, () -> service.permiteStockNegativo());
        assertThrows(EntityNotFoundException.class, () -> service.obtenerLimiteCreditoDefault());
    }

    @Test
    @DisplayName("actualizarConfiguracion: actualiza con zona IANA válida y redondea límite a 2 decimales")
    void actualizar_datosValidos_actualizaEntidad() {
        when(repository.findById((short) 1)).thenReturn(Optional.of(config));

        ConfiguracionLocalActualizarRequest dto = new ConfiguracionLocalActualizarRequest(
                "Super Nuevo", "Razón SA", "30719999998", "Av. 13 500", "2215551234",
                "UTC", new BigDecimal("0.00"), false
        );

        ConfiguracionLocalResponse res = service.actualizarConfiguracion(dto);

        assertEquals("Super Nuevo", res.nombreFantasia());
        assertEquals("UTC", res.zonaHoraria());
        assertEquals(new BigDecimal("0.00"), res.limiteCreditoDefault());
        assertFalse(res.permiteStockNegativo());
    }

    @Test
    @DisplayName("actualizarConfiguracion: rechaza zona horaria IANA inválida con IllegalArgumentException")
    void actualizar_zonaInvalida_lanzaIllegalArgument() {
        when(repository.findById((short) 1)).thenReturn(Optional.of(config));

        ConfiguracionLocalActualizarRequest dto = new ConfiguracionLocalActualizarRequest(
                "Super", null, null, null, null,
                "Argentina/La_Plata_Inventada", new BigDecimal("5000.00"), true
        );

        assertThrows(IllegalArgumentException.class, () -> service.actualizarConfiguracion(dto));
        // Mantiene la zona horaria anterior intacta
        assertEquals(ZoneId.of("America/Argentina/Buenos_Aires"), config.getZonaHoraria());
    }
}