package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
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
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CajaControllerTest {

    @Mock
    private CajaService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CajaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/cajas y /{id}: responde 200 y 404")
    void listarYBuscar_codigosHttp() throws Exception {
        var authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("cajas:gestionar"))
        );
        when(service.listarCajas(true)).thenReturn(List.of(
                new CajaListResponse(1L, "Caja 1", "Salón", true, 10L, new BigDecimal("500.00"))
        ));
        when(service.buscarCaja(1L, true)).thenReturn(new CajaDetailResponse(
                1L, "Caja 1", "Salón", true, 10L, new BigDecimal("500.00"),
                OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC)
        ));
        when(service.buscarCaja(99L, true)).thenThrow(new EntityNotFoundException("No encontrada"));

        mockMvc.perform(get("/api/cajas").principal(authAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Caja 1"))
                .andExpect(jsonPath("$[0].cuentaFondoId").value(10))
                .andExpect(jsonPath("$[0].saldoActual").value(500.00));

        mockMvc.perform(get("/api/cajas/1").principal(authAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.cuentaFondoId").value(10))
                .andExpect(jsonPath("$.saldoActual").value(500.00));

        mockMvc.perform(get("/api/cajas/99").principal(authAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/cajas: para cajas:operar solicita ocultar saldo en cajas con turno abierto")
    void listar_operador_pideOcultarSaldoAbierta() throws Exception {
        var authOperador = new UsernamePasswordAuthenticationToken(
                "vendedor", null, List.of(new SimpleGrantedAuthority("cajas:operar"))
        );
        when(service.listarCajas(false)).thenReturn(List.of(
                new CajaListResponse(1L, "Caja 1", "Salón", true, 10L, null)
        ));

        mockMvc.perform(get("/api/cajas").principal(authOperador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].saldoActual").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/cajas: acepta longitudes límite (100 y 255) y rechaza exceso (101 y 256)")
    void crear_limitesDeLongitud() throws Exception {
        String nombre100 = "C".repeat(100);
        String ubicacion255 = "U".repeat(255);
        when(service.crearCaja(any(CrearCajaRequest.class))).thenReturn(new CajaDetailResponse(
                1L, nombre100, ubicacion255, true, 10L, BigDecimal.ZERO,
                OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC)
        ));

        mockMvc.perform(post("/api/cajas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "ubicacion": "%s",
                                  "cuentaFondoId": 10
                                }
                                """.formatted(nombre100, ubicacion255)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/cajas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "ubicacion": "%s",
                                  "cuentaFondoId": null
                                }
                                """.formatted("C".repeat(101), "U".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.ubicacion").exists())
                .andExpect(jsonPath("$.fieldErrors.cuentaFondoId").exists());
    }

    @Test
    @DisplayName("PUT y PATCH activar/desactivar: devuelven 200, 204 y 409 ante conflicto")
    void editarActivarDesactivar_codigosHttp() throws Exception {
        when(service.editarCaja(eq(1L), any(CrearCajaRequest.class))).thenReturn(new CajaDetailResponse(
                1L, "Caja 1 Edit", "Salón", true, 10L, BigDecimal.ZERO,
                OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC)
        ));

        mockMvc.perform(put("/api/cajas/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Caja 1 Edit\",\"ubicacion\":\"Salón\",\"cuentaFondoId\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Caja 1 Edit"));

        mockMvc.perform(patch("/api/cajas/1/activar")).andExpect(status().isNoContent());
        verify(service).activarCaja(1L);

        // Camino feliz de desactivación
        mockMvc.perform(patch("/api/cajas/1/desactivar")).andExpect(status().isNoContent());
        verify(service).desactivarCaja(1L);

        // Conflicto al desactivar con sesión abierta
        doThrow(new IllegalStateException("Tiene sesión abierta")).when(service).desactivarCaja(1L);
        mockMvc.perform(patch("/api/cajas/1/desactivar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}