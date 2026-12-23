package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import com.doulos.agora_pos.ventas.dto.venta.*;
import com.doulos.agora_pos.ventas.service.VentaService;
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
class VentaControllerTest {

    @Mock private VentaService service;
    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new VentaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/ventas/sesion/{sesionCajaId}: devuelve las ventas de la sesión")
    void listarPorSesion_devuelve200() throws Exception {
        when(service.listarPorSesion(1L)).thenReturn(List.of(crearRespuestaVenta(UUID.randomUUID())));

        mockMvc.perform(get("/api/ventas/sesion/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].sesionCajaId").value(1));
    }

    @Test
    @DisplayName("GET /api/ventas: devuelve las ventas dentro del rango de fechas ISO")
    void listarPorRango_fechasValidas_devuelve200() throws Exception {
        OffsetDateTime desde = OffsetDateTime.parse("2026-12-01T00:00:00Z");
        OffsetDateTime hasta = OffsetDateTime.parse("2026-12-31T23:59:59Z");
        when(service.listarPorRango(desde, hasta)).thenReturn(List.of(crearRespuestaVenta(UUID.randomUUID())));

        mockMvc.perform(get("/api/ventas")
                        .param("desde", "2026-12-01T00:00:00Z")
                        .param("hasta", "2026-12-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    @DisplayName("GET /api/ventas: responde 400 si faltan los parámetros de rango")
    void listarPorRango_sinParametros_devuelve400() throws Exception {
        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/ventas/{id}: devuelve el detalle de la venta")
    void obtener_existente_devuelve200() throws Exception {
        when(service.obtenerDetalle(10L)).thenReturn(crearRespuestaVenta(UUID.randomUUID()));

        mockMvc.perform(get("/api/ventas/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"));
    }

    @Test
    @DisplayName("POST /api/ventas: venta válida responde 201")
    void crear_valido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        when(service.registrarVenta(any(CrearVentaRequest.class), eq(usuario)))
                .thenReturn(crearRespuestaVenta(key));

        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": 1,
                                  "items": [{"productoId": 10, "cantidad": 1}],
                                  "pagos": [{"medioPagoId": 1, "montoBase": 1000.00, "omitirAjuste": false}]
                                }
                                """.formatted(key)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    @DisplayName("POST /api/ventas: rechaza nulos y listas vacías con 400")
    void crear_bordesInvalidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/ventas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":null,\"sesionCajaId\":null,\"items\":[],\"pagos\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.sesionCajaId").exists())
                .andExpect(jsonPath("$.fieldErrors.items").exists())
                .andExpect(jsonPath("$.fieldErrors.pagos").exists());
    }

    @Test
    @DisplayName("POST /api/ventas/{id}/anular: motivo vacío responde 400")
    void anular_motivoVacio_devuelve400() throws Exception {
        mockMvc.perform(post("/api/ventas/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());
    }

    @Test
    @DisplayName("POST /api/ventas/{id}/anular: motivo válido responde 200")
    void anular_valido_devuelve200() throws Exception {
        VentaResponse anulada = new VentaResponse(
                10L, UUID.randomUUID(), 1L, "Caja 1", 1L, "Cajero", null, null,
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.TEN,
                EstadoOperacion.ANULADA, OffsetDateTime.now(ZoneOffset.UTC),
                OffsetDateTime.now(ZoneOffset.UTC), "Cajero", "Error", List.of(), List.of()
        );
        when(service.anularVenta(eq(10L), any(AnularVentaRequest.class), eq(usuario))).thenReturn(anulada);

        mockMvc.perform(post("/api/ventas/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Error\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));
    }

    @Test
    @DisplayName("POST /api/ventas/simular: responde 200 sin pagos y 400 con items vacíos")
    void simular_validoEInvalido() throws Exception {
        SimularVentaResponse resp = new SimularVentaResponse(
                new BigDecimal("1000.00"), new BigDecimal("100.00"), new BigDecimal("900.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("900.00"), List.of(), List.of()
        );
        when(service.simularVenta(any(SimularVentaRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(post("/api/ventas/simular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": [{\"productoId\": 10, \"cantidad\": 1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotalBruto").value(1000.00))
                .andExpect(jsonPath("$.ahorroPromociones").value(100.00))
                .andExpect(jsonPath("$.total").value(900.00));

        mockMvc.perform(post("/api/ventas/simular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    private VentaResponse crearRespuestaVenta(UUID key) {
        return new VentaResponse(
                10L, key, 1L, "Caja 1", 1L,  "Cajero", null, null,
                new BigDecimal("1000.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1000.00"),
                EstadoOperacion.CONFIRMADA, OffsetDateTime.now(ZoneOffset.UTC), null, null, null, List.of(), List.of()
        );
    }
}