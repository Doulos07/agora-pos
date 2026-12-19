package com.doulos.agora_pos.compras.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.compras.dto.*;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;
import com.doulos.agora_pos.compras.service.CompraPagoService;
import com.doulos.agora_pos.compras.service.CompraService;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CompraControllerTest {

    @Mock private CompraService compraService;
    @Mock private CompraPagoService compraPagoService;

    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Comprador").email("comp@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new CompraController(compraService, compraPagoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /api/compras: compra válida responde 201 y valida bordes en items")
    void crear_validoYCasosLimite() throws Exception {
        UUID key = UUID.randomUUID();
        CompraResponse resp = new CompraResponse(
                10L, key, 1L, "Distri SA", 1L, "Comprador", "FAC-1",
                EstadoOperacion.CONFIRMADA, EstadoPago.PENDIENTE, new BigDecimal("600.00"),
                OffsetDateTime.now(ZoneOffset.UTC), null, null, null, List.of()
        );
        when(compraService.registrarCompra(any(CrearCompraRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "proveedorId": 1,
                                  "nroComprobante": "FAC-1",
                                  "items": [
                                    {"productoId": 5, "cantidadBultos": 1.000, "unidadesPorBulto": 6, "costoUnitario": 100.0000}
                                  ]
                                }
                                """.formatted(key)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));

        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": null,
                                  "proveedorId": null,
                                  "nroComprobante": "%s",
                                  "items": []
                                }
                                """.formatted("F".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.proveedorId").exists())
                .andExpect(jsonPath("$.fieldErrors.nroComprobante").exists())
                .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    @Test
    @DisplayName("POST /api/compras/{id}/anular: motivo vacío devuelve 400 y motivo válido 200")
    void anular_validacionYOk() throws Exception {
        mockMvc.perform(post("/api/compras/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());

        CompraResponse anulada = new CompraResponse(
                10L, UUID.randomUUID(), 1L, "Distri SA", 1L, "Comprador", "FAC-1",
                EstadoOperacion.ANULADA, EstadoPago.PENDIENTE, new BigDecimal("600.00"),
                OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC), "Comprador", "Error", List.of()
        );
        when(compraService.anularCompra(eq(10L), any(AnularCompraRequest.class), eq(usuario))).thenReturn(anulada);

        mockMvc.perform(post("/api/compras/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Error\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));
    }

    @Test
    @DisplayName("POST /api/compras/{id}/pagos: valida monto > 0, 2 decimales y responde 201")
    void registrarPago_validacionYOk() throws Exception {
        mockMvc.perform(post("/api/compras/10/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "cuentaFondoId": 1,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 0.00
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.monto").exists());

        UUID key = UUID.randomUUID();
        CompraPagoResponse pago = new CompraPagoResponse(
                3L, key, 10L, 1L, "Banco", FormaPago.TRANSFERENCIA, null, 1L, "Comprador",
                new BigDecimal("300.00"), EstadoPago.PARCIAL, new BigDecimal("300.00"), "TRF-1", OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(compraPagoService.registrarPago(eq(10L), any(RegistrarCompraPagoRequest.class), eq(usuario))).thenReturn(pago);

        mockMvc.perform(post("/api/compras/10/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "cuentaFondoId": 1,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 300.00,
                                  "comprobantePago": "TRF-1"
                                }
                                """.formatted(key)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoPagoCompra").value("PARCIAL"));
    }
}