package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.DevolucionResponse;
import com.doulos.agora_pos.ventas.entity.enums.MotivoDevolucionCategoria;
import com.doulos.agora_pos.ventas.service.DevolucionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DevolucionControllerTest {

    @Mock private DevolucionService service;
    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new DevolucionController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/devoluciones: lista por rango de fechas y responde 200")
    void listarPorRango_devuelve200() throws Exception {
        when(service.listarPorRango(any(), any())).thenReturn(List.of(crearRespuestaDevolucion(UUID.randomUUID())));

        mockMvc.perform(get("/api/devoluciones").param("desde", "2026-12-01").param("hasta", "2026-12-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].motivoCategoria").value("DEFECTUOSO"))
                .andExpect(jsonPath("$[0].motivo").value("Defectuoso"));
    }

    @Test
    @DisplayName("GET /api/devoluciones/venta/{ventaId}: devuelve las devoluciones de la venta")
    void listarPorVenta_devuelve200() throws Exception {
        when(service.listarPorVenta(10L)).thenReturn(List.of(crearRespuestaDevolucion(UUID.randomUUID())));

        mockMvc.perform(get("/api/devoluciones/venta/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].ventaId").value(10));
    }

    @Test
    @DisplayName("GET /api/devoluciones/{id}: devuelve el detalle de la devolución")
    void obtener_existente_devuelve200() throws Exception {
        when(service.obtenerDetalle(1L)).thenReturn(crearRespuestaDevolucion(UUID.randomUUID()));

        mockMvc.perform(get("/api/devoluciones/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.motivo").value("Defectuoso"));
    }

    @Test
    @DisplayName("POST /api/devoluciones: devolución válida responde 201")
    void crear_valido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        when(service.registrarDevolucion(any(CrearDevolucionRequest.class), eq(usuario)))
                .thenReturn(crearRespuestaDevolucion(key));

        mockMvc.perform(post("/api/devoluciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "ventaId": 10,
                                  "sesionCajaId": 1,
                                  "medioPagoId": 1,
                                  "motivoCategoria": "DEFECTUOSO",
                                  "motivo": "Defectuoso",
                                  "items": [{"ventaItemId": 100, "cantidad": 1, "reingresaStock": true}]
                                }
                                """.formatted(key)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/devoluciones: rechaza campos obligatorios nulos, motivo vacío e items vacíos con 400")
    void crear_bordesInvalidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/devoluciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": null,
                                  "ventaId": null,
                                  "sesionCajaId": null,
                                  "medioPagoId": null,
                                  "motivo": "   ",
                                  "items": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.ventaId").exists())
                .andExpect(jsonPath("$.fieldErrors.sesionCajaId").exists())
                .andExpect(jsonPath("$.fieldErrors.medioPagoId").exists())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists())
                .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    private DevolucionResponse crearRespuestaDevolucion(UUID key) {
        return new DevolucionResponse(
                1L, key, 10L, 1L, 1L, "Cajero", 1L, "Efectivo",
                new BigDecimal("500.00"), MotivoDevolucionCategoria.DEFECTUOSO,
                "Defectuoso", OffsetDateTime.now(ZoneOffset.UTC), List.of()
        );
    }
}