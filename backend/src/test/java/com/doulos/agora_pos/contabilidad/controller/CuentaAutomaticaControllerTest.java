package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CuentaAutomaticaControllerTest {

    @Mock
    private CuentaAutomaticaService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CuentaAutomaticaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/contabilidad/cuentas-automaticas: devuelve lista con asignadas y sin asignar")
    void listar_devuelve200() throws Exception {
        when(service.listarTodas()).thenReturn(List.of(
                new CuentaAutomaticaResponse(ConceptoContable.VENTAS, 1L, "4.1.01", "Ventas"),
                CuentaAutomaticaResponse.sinAsignar(ConceptoContable.CMV)
        ));

        mockMvc.perform(get("/api/contabilidad/cuentas-automaticas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].concepto").value("VENTAS"))
                .andExpect(jsonPath("$[1].cuentaContableId").doesNotExist());
    }

    @Test
    @DisplayName("PUT /{concepto}: asigna cuenta válida (200) y valida errores 400, 404 y 409")
    void asignar_casosValidosYDeError() throws Exception {
        when(service.asignarCuenta(ConceptoContable.VENTAS, 5L))
                .thenReturn(new CuentaAutomaticaResponse(ConceptoContable.VENTAS, 5L, "4.1.01", "Ventas"));

        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/VENTAS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": 5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentaContableId").value(5));

        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/VENTAS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.cuentaContableId").exists());

        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/CONCEPTO_INVALIDO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": 5}"))
                .andExpect(status().isBadRequest());

        when(service.asignarCuenta(ConceptoContable.CMV, 99L)).thenThrow(new EntityNotFoundException("No encontrada"));
        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/CMV")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": 99}"))
                .andExpect(status().isNotFound());

        when(service.asignarCuenta(ConceptoContable.CMV, 8L)).thenThrow(new IllegalStateException("No imputable"));
        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/CMV")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": 8}"))
                .andExpect(status().isConflict());
    }
}