package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReconciliacionControllerTest {

    @Mock
    private ReconciliacionService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReconciliacionController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /ultimo: responde 204 antes de la primera corrida y 200 cuando existe reporte")
    void obtenerUltimo_vacioYPresente() throws Exception {
        when(service.obtenerUltimoReporte()).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/contabilidad/reconciliacion/ultimo"))
                .andExpect(status().isNoContent());

        ReporteReconciliacionResponse reporte = ReporteReconciliacionResponse.de(
                OffsetDateTime.now(ZoneOffset.UTC), List.of()
        );
        when(service.obtenerUltimoReporte()).thenReturn(Optional.of(reporte));
        mockMvc.perform(get("/api/contabilidad/reconciliacion/ultimo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consistente").value(true))
                .andExpect(jsonPath("$.totalDiscrepancias").value(0));
    }

    @Test
    @DisplayName("POST /ejecutar: devuelve 200 con detalle de discrepancias cuando existen")
    void ejecutar_conDiscrepancia_devuelve200() throws Exception {
        DiscrepanciaCache disc = DiscrepanciaCache.de(
                TipoCacheReconciliacion.SALDO_CLIENTE, 3L, "Juan",
                new BigDecimal("200.00"), new BigDecimal("150.00")
        );
        ReporteReconciliacionResponse reporte = ReporteReconciliacionResponse.de(
                OffsetDateTime.now(ZoneOffset.UTC), List.of(disc)
        );
        when(service.ejecutarAhora()).thenReturn(reporte);

        mockMvc.perform(post("/api/contabilidad/reconciliacion/ejecutar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consistente").value(false))
                .andExpect(jsonPath("$.totalDiscrepancias").value(1))
                .andExpect(jsonPath("$.discrepancias[0].diferencia").value(50.00));
    }
}