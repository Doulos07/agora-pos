package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CuentaContableControllerTest {

    @Mock
    private CuentaContableService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CuentaContableController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/contabilidad/cuentas-contable: pasa filtros opcionales y rechaza enum inválido con 400")
    void listar_filtrosYTipoInvalido() throws Exception {
        CuentaContableResponse res = new CuentaContableResponse(1L, null, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, true, true);
        when(service.obtenerCuentas(TipoCuentaContable.ACTIVO, true, true)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/contabilidad/cuentas-contable")
                        .param("tipo", "ACTIVO")
                        .param("imputable", "true")
                        .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("1.1.01"));

        mockMvc.perform(get("/api/contabilidad/cuentas-contable").param("tipo", "INEXISTENTE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/contabilidad/cuentas-contable: acepta longitudes límite (50 y 255) y responde 201")
    void crear_enLimiteExacto_responde201() throws Exception {
        String codigo50 = "1".repeat(50);
        String nombre255 = "A".repeat(255);
        when(service.crearCuentaContable(any(CuentaContableRequest.class)))
                .thenReturn(new CuentaContableResponse(10L, null, codigo50, nombre255, TipoCuentaContable.ACTIVO, true, true));

        mockMvc.perform(post("/api/contabilidad/cuentas-contable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "padreId": null,
                                  "codigo": "%s",
                                  "nombre": "%s",
                                  "tipo": "ACTIVO",
                                  "imputable": true
                                }
                                """.formatted(codigo50, nombre255)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @DisplayName("POST /api/contabilidad/cuentas-contable: rechaza longitudes excedidas (51 y 256) y nulos con 400")
    void crear_fueraDeLimite_responde400() throws Exception {
        mockMvc.perform(post("/api/contabilidad/cuentas-contable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "%s",
                                  "nombre": "%s",
                                  "tipo": null,
                                  "imputable": null
                                }
                                """.formatted("1".repeat(51), "A".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.codigo").exists())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.tipo").exists())
                .andExpect(jsonPath("$.fieldErrors.imputable").exists());
    }

    @Test
    @DisplayName("GET/PUT/DELETE/PATCH /{id}: mapea 404, 200, 204 y 409 correctamente")
    void operacionesPorId_codigosHttp() throws Exception {
        when(service.obtenerCuenta(99L)).thenThrow(new EntityNotFoundException("No existe"));
        mockMvc.perform(get("/api/contabilidad/cuentas-contable/99"))
                .andExpect(status().isNotFound());

        CuentaContableResponse editada = new CuentaContableResponse(5L, null, "1.1", "Caja Editada", TipoCuentaContable.ACTIVO, true, true);
        when(service.editarCuenta(eq(5L), any(CuentaContableRequest.class))).thenReturn(editada);
        mockMvc.perform(put("/api/contabilidad/cuentas-contable/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"1.1\",\"nombre\":\"Caja Editada\",\"tipo\":\"ACTIVO\",\"imputable\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Caja Editada"));

        mockMvc.perform(delete("/api/contabilidad/cuentas-contable/5"))
                .andExpect(status().isNoContent());
        verify(service).desactivarCuenta(5L);

        when(service.activarCuenta(5L)).thenThrow(new IllegalStateException("Padre inactivo"));
        mockMvc.perform(patch("/api/contabilidad/cuentas-contable/5/activar"))
                .andExpect(status().isConflict());
    }
}