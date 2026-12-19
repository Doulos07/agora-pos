package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.clientes.dto.cobro.CobroClienteResponse;
import com.doulos.agora_pos.clientes.dto.cobro.RegistrarCobroClienteRequest;
import com.doulos.agora_pos.clientes.service.CobroClienteService;
import com.doulos.agora_pos.shared.exception.BusinessException;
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
class CobroClienteControllerTest {

    @Mock
    private CobroClienteService service;

    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new CobroClienteController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/cobros-cliente/cliente/{id}: devuelve historial del cliente")
    void listarPorCliente_devuelve200() throws Exception {
        CobroClienteResponse cobro = new CobroClienteResponse(
                10L, UUID.randomUUID(), 5L, "Ana", 1L, "Caja 1", FormaPago.EFECTIVO,
                2L, 1L, "Cajero", new BigDecimal("500.00"), BigDecimal.ZERO, "REC-1", null, OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.listarPorCliente(5L)).thenReturn(List.of(cobro));

        mockMvc.perform(get("/api/cobros-cliente/cliente/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    @DisplayName("POST /api/cobros-cliente: acepta bordes válidos (monto=0.01, comprobante=200) y responde 201")
    void registrar_bordeValido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        String comp200 = "R".repeat(200);
        CobroClienteResponse resp = new CobroClienteResponse(
                11L, key, 5L, "Ana", 1L, "Caja 1", FormaPago.EFECTIVO,
                2L, 1L, "Cajero", new BigDecimal("0.01"), new BigDecimal("-0.01"), comp200, null, OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.registrarCobro(any(RegistrarCobroClienteRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(post("/api/cobros-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": 5,
                                  "cuentaFondoId": 1,
                                  "formaPago": "EFECTIVO",
                                  "monto": 0.01,
                                  "comprobantePago": "%s"
                                }
                                """.formatted(key, comp200)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11));
    }

    @Test
    @DisplayName("POST /api/cobros-cliente: rechaza monto <= 0, 3 decimales, comprobante > 200 y nulos")
    void registrar_bordesInvalidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/cobros-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": null,
                                  "clienteId": null,
                                  "cuentaFondoId": null,
                                  "formaPago": null,
                                  "monto": 0.00,
                                  "comprobantePago": "%s"
                                }
                                """.formatted("R".repeat(201))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.clienteId").exists())
                .andExpect(jsonPath("$.fieldErrors.cuentaFondoId").exists())
                .andExpect(jsonPath("$.fieldErrors.formaPago").exists())
                .andExpect(jsonPath("$.fieldErrors.monto").exists())
                .andExpect(jsonPath("$.fieldErrors.comprobantePago").exists());

        mockMvc.perform(post("/api/cobros-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": 5,
                                  "cuentaFondoId": 1,
                                  "formaPago": "EFECTIVO",
                                  "monto": 10.123
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.monto").exists());
    }

    @Test
    @DisplayName("POST /api/cobros-cliente: propaga 422 cuando formaPago no es EFECTIVO en caja física")
    void registrar_reglaNegocio_devuelve422() throws Exception {
        when(service.registrarCobro(any(), eq(usuario)))
                .thenThrow(BusinessException.unprocessable("Un cobro dirigido a una caja física debe ser en EFECTIVO"));

        mockMvc.perform(post("/api/cobros-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": 5,
                                  "cuentaFondoId": 1,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 100.00
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422));
    }
}