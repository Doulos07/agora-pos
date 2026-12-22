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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    @DisplayName("GET /api/compras: pasa filtro proveedorId y devuelve el listado")
    void listar_conProveedorId_devuelve200() throws Exception {
        when(compraService.listar(1L)).thenReturn(List.of(crearRespuestaCompra(UUID.randomUUID())));

        mockMvc.perform(get("/api/compras").param("proveedorId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    @DisplayName("GET /api/compras/{id}: devuelve el detalle de la compra")
    void obtener_existente_devuelve200() throws Exception {
        when(compraService.obtenerDetalle(10L)).thenReturn(crearRespuestaCompra(UUID.randomUUID()));

        mockMvc.perform(get("/api/compras/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.nroComprobante").value("FAC-1"));
    }

    @Test
    @DisplayName("GET /api/compras/{id}/pagos: devuelve los pagos asociados a la compra")
    void listarPagos_devuelve200() throws Exception {
        when(compraPagoService.listarPorCompra(10L)).thenReturn(List.of(crearRespuestaPago(UUID.randomUUID())));

        mockMvc.perform(get("/api/compras/10/pagos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].estadoPagoCompra").value("PARCIAL"));
    }

    @Test
    @DisplayName("POST /api/compras: compra válida responde 201")
    void crear_valido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        when(compraService.registrarCompra(any(CrearCompraRequest.class), eq(usuario)))
                .thenReturn(crearRespuestaCompra(key));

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
    }

    @Test
    @DisplayName("POST /api/compras: rechaza nulos, comprobante > 100 e items vacíos con 400")
    void crear_bordeInvalido_devuelve400() throws Exception {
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
    @DisplayName("POST /api/compras/{id}/anular: motivo vacío devuelve 400")
    void anular_motivoVacio_devuelve400() throws Exception {
        mockMvc.perform(post("/api/compras/10/anular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());
    }

    @Test
    @DisplayName("POST /api/compras/{id}/anular: motivo válido responde 200")
    void anular_valido_devuelve200() throws Exception {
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
    @DisplayName("POST /api/compras/{id}/pagos: monto <= 0 devuelve 400")
    void registrarPago_montoInvalido_devuelve400() throws Exception {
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
    }

    @Test
    @DisplayName("POST /api/compras/{id}/pagos: pago válido responde 201")
    void registrarPago_valido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        when(compraPagoService.registrarPago(eq(10L), any(RegistrarCompraPagoRequest.class), eq(usuario)))
                .thenReturn(crearRespuestaPago(key));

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

    private CompraResponse crearRespuestaCompra(UUID key) {
        return new CompraResponse(
                10L, key, 1L, "Distri SA", 1L, "Comprador", "FAC-1",
                EstadoOperacion.CONFIRMADA, EstadoPago.PENDIENTE, new BigDecimal("600.00"),
                OffsetDateTime.now(ZoneOffset.UTC), null, null, null, List.of()
        );
    }

    private CompraPagoResponse crearRespuestaPago(UUID key) {
        return new CompraPagoResponse(
                3L, key, 10L, 1L, "Banco", FormaPago.TRANSFERENCIA, null, 1L, "Comprador",
                new BigDecimal("300.00"), EstadoPago.PARCIAL, new BigDecimal("300.00"), "TRF-1",
                OffsetDateTime.now(ZoneOffset.UTC)
        );
    }
}