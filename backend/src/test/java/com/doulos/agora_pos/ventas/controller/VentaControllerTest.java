package com.doulos.agora_pos.ventas.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import com.doulos.agora_pos.ventas.dto.venta.AnularVentaRequest;
import com.doulos.agora_pos.ventas.dto.venta.CrearVentaRequest;
import com.doulos.agora_pos.ventas.dto.venta.VentaResponse;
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
    @DisplayName("POST /api/ventas: venta válida responde 201 y listas vacías o nulos responden 400")
    void crear_validoYCasosLimite() throws Exception {
        UUID key = UUID.randomUUID();
        VentaResponse resp = new VentaResponse(
                10L, key, 1L, 1L, "Cajero", null, null,
                new BigDecimal("1000.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1000.00"),
                EstadoOperacion.CONFIRMADA, OffsetDateTime.now(ZoneOffset.UTC), null, null, null, List.of(), List.of()
        );
        when(service.registrarVenta(any(CrearVentaRequest.class), eq(usuario))).thenReturn(resp);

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
    @DisplayName("POST /{id}/anular y GET /api/ventas: valida motivo obligatorio y parámetros de rango")
    void anularYRango_validaciones() throws Exception {
        mockMvc.perform(post("/api/ventas/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());

        when(service.anularVenta(eq(10L), any(AnularVentaRequest.class), eq(usuario))).thenReturn(new VentaResponse(
                10L, UUID.randomUUID(), 1L, 1L, "Cajero", null, null,
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.TEN,
                EstadoOperacion.ANULADA, OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC), "Cajero", "Error", List.of(), List.of()
        ));

        mockMvc.perform(post("/api/ventas/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Error\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        // Falta parámetro requerido 'desde' -> 400
        mockMvc.perform(get("/api/ventas")).andExpect(status().isBadRequest());
    }
}