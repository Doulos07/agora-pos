package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoActualizarRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CuentaFondoControllerTest {

    @Mock
    private CuentaFondoService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CuentaFondoController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/contabilidad/cuentas-fondo y /{id}: responde 200 y 404")
    void listarYObtener_codigosHttp() throws Exception {
        CuentaFondoResponse dto = new CuentaFondoResponse(1L, 10L, "Caja 1", TipoCuentaFondo.EFECTIVO, BigDecimal.ZERO, true);
        when(service.obtenerListaCuentaFondo(false)).thenReturn(List.of(dto));
        when(service.obtenerCuentaId(1L)).thenReturn(dto);
        when(service.obtenerCuentaId(99L)).thenThrow(new EntityNotFoundException("No encontrada"));

        mockMvc.perform(get("/api/contabilidad/cuentas-fondo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Caja 1"))
                .andExpect(jsonPath("$[0].saldoActual").doesNotExist());

        var authSupervisor = new UsernamePasswordAuthenticationToken(
                "supervisor", null, List.of(new SimpleGrantedAuthority("cajas:auditar"))
        );
        mockMvc.perform(get("/api/contabilidad/cuentas-fondo").principal(authSupervisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].saldoActual").value(0));

        mockMvc.perform(get("/api/contabilidad/cuentas-fondo/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("EFECTIVO"))
                .andExpect(jsonPath("$.saldoActual").doesNotExist());

        mockMvc.perform(get("/api/contabilidad/cuentas-fondo/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/contabilidad/cuentas-fondo: valores en borde válido (id=1, nombre=255) devuelven 201")
    void crear_bordeValido_devuelve201() throws Exception {
        String nombre255 = "F".repeat(255);
        when(service.crearCuenta(any(CrearCuentaFondoRequest.class)))
                .thenReturn(new CuentaFondoResponse(1L, 1L, nombre255, TipoCuentaFondo.BANCO, BigDecimal.ZERO, true));

        mockMvc.perform(post("/api/contabilidad/cuentas-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cuentaContableId": 1,
                                  "nombre": "%s",
                                  "tipo": "BANCO"
                                }
                                """.formatted(nombre255)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/contabilidad/cuentas-fondo: rechaza id<=0, nombre>255 y tipo nulo con 400")
    void crear_valoresLimiteInvalidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/contabilidad/cuentas-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cuentaContableId": 0,
                                  "nombre": "%s",
                                  "tipo": null
                                }
                                """.formatted("F".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.cuentaContableId").exists())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.tipo").exists());
    }

    @Test
    @DisplayName("POST /api/contabilidad/cuentas-fondo: mapea conflicto 409 por RN-CON-08")
    void crear_cuentaDuplicada_devuelve409() throws Exception {
        when(service.crearCuenta(any())).thenThrow(BusinessException.conflict("Cuenta contable ya vinculada"));

        mockMvc.perform(post("/api/contabilidad/cuentas-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": 10, \"nombre\": \"Caja 2\", \"tipo\": \"EFECTIVO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("PUT y PATCH activar/desactivar: validan @Valid y responden 200/204/400")
    void editarYEstados_codigosHttp() throws Exception {
        when(service.editarCuenta(eq(1L), any(CuentaFondoActualizarRequest.class)))
                .thenReturn(new CuentaFondoResponse(1L, 10L, "Caja Renombrada", TipoCuentaFondo.EFECTIVO, BigDecimal.ZERO, true));

        mockMvc.perform(put("/api/contabilidad/cuentas-fondo/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Caja Renombrada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Caja Renombrada"));

        mockMvc.perform(put("/api/contabilidad/cuentas-fondo/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists());

        mockMvc.perform(patch("/api/contabilidad/cuentas-fondo/1/activar")).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/contabilidad/cuentas-fondo/1/desactivar")).andExpect(status().isNoContent());
        verify(service).activarCuenta(1L);
        verify(service).desactivarCuenta(1L);
    }
}