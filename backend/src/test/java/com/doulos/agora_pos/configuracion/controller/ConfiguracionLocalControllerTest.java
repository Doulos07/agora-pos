package com.doulos.agora_pos.configuracion.controller;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ConfiguracionLocalControllerTest {

    @Mock
    private ConfiguracionLocalService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ConfiguracionLocalController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/configuracion: devuelve la configuración actual")
    void obtener_devuelve200() throws Exception {
        when(service.obtenerConfiguracion()).thenReturn(new ConfiguracionLocalResponse(
                (short) 1, "Ágora", "Ágora SRL", "30710000008", "Calle 7", "221400",
                "America/Argentina/Buenos_Aires", new BigDecimal("10000.00"), true
        ));

        mockMvc.perform(get("/api/configuracion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreFantasia").value("Ágora"))
                .andExpect(jsonPath("$.permiteStockNegativo").value(true));
    }

    @Test
    @DisplayName("PUT /api/configuracion: acepta bordes válidos (cuit=20, tel=50, limite=0.00) y devuelve 200")
    void editar_bordesValidos_devuelve200() throws Exception {
        String cuit20 = "3".repeat(20);
        String tel50 = "2".repeat(50);
        when(service.actualizarConfiguracion(any(ConfiguracionLocalActualizarRequest.class)))
                .thenReturn(new ConfiguracionLocalResponse(
                        (short) 1, "Ágora", null, cuit20, null, tel50, "UTC", BigDecimal.ZERO, false
                ));

        mockMvc.perform(put("/api/configuracion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreFantasia": "Ágora",
                                  "cuit": "%s",
                                  "telefono": "%s",
                                  "zonaHoraria": "UTC",
                                  "limiteCreditoDefault": 0.00,
                                  "permiteStockNegativo": false
                                }
                                """.formatted(cuit20, tel50)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zonaHoraria").value("UTC"));
    }

    @Test
    @DisplayName("PUT /api/configuracion: rechaza longitudes excedidas, límite negativo y campos nulos con 400")
    void editar_bordesInvalidos_devuelve400() throws Exception {
        mockMvc.perform(put("/api/configuracion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreFantasia": "   ",
                                  "cuit": "%s",
                                  "telefono": "%s",
                                  "zonaHoraria": "%s",
                                  "limiteCreditoDefault": -0.01,
                                  "permiteStockNegativo": null
                                }
                                """.formatted("3".repeat(21), "2".repeat(51), "Z".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombreFantasia").exists())
                .andExpect(jsonPath("$.fieldErrors.cuit").exists())
                .andExpect(jsonPath("$.fieldErrors.telefono").exists())
                .andExpect(jsonPath("$.fieldErrors.zonaHoraria").exists())
                .andExpect(jsonPath("$.fieldErrors.limiteCreditoDefault").exists())
                .andExpect(jsonPath("$.fieldErrors.permiteStockNegativo").exists());
    }

    @Test
    @DisplayName("PUT /api/configuracion: zona horaria inválida responde 400")
    void editar_zonaInvalida_devuelve400() throws Exception {
        when(service.actualizarConfiguracion(any()))
                .thenThrow(new IllegalArgumentException("Zona horaria inválida: Marte/Olimpo"));

        mockMvc.perform(put("/api/configuracion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreFantasia": "Ágora",
                                  "zonaHoraria": "Marte/Olimpo",
                                  "limiteCreditoDefault": 100.00,
                                  "permiteStockNegativo": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}