package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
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
class MovimientoFondoControllerTest {

    @Mock
    private MovimientoFondoService service;

    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Tesorero").email("tes@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new MovimientoFondoController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/movimientos-fondo: lista movimientos filtrados y responde 200")
    void listar_devuelve200() throws Exception {
        UUID key = UUID.randomUUID();
        MovimientoFondoResponse resp = new MovimientoFondoResponse(
                10L, key, TipoMovimientoFondo.TRANSFERENCIA, 1L, "Caja 1", 2L, "Caja Fuerte",
                null, null, null, 5L, 1L, "Supervisor",
                new BigDecimal("500.00"), "Pase a caja fuerte", OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.listar(any(), any(), any(), any(), eq(false))).thenReturn(List.of(resp));

        mockMvc.perform(get("/api/movimientos-fondo").param("tipo", "TRANSFERENCIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("TRANSFERENCIA"))
                .andExpect(jsonPath("$[0].monto").value(500.00));
    }

    @Test
    @DisplayName("POST /api/movimientos-fondo: monto mínimo 0.01 responde 201")
    void registrar_montoMinimoValido_devuelve201() throws Exception {
        UUID key = UUID.randomUUID();
        MovimientoFondoResponse resp = new MovimientoFondoResponse(
                10L, key, TipoMovimientoFondo.APORTE, null, null, 1L, "Caja 1",
                3L, "3.1.01", "Capital", 5L, 1L, "Tesorero",
                new BigDecimal("0.01"), "Ajuste mínimo", OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.registrarMovimiento(any(MovimientoFondoRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(post("/api/movimientos-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "tipo": "APORTE",
                                  "cuentaFondoDestinoId": 1,
                                  "cuentaContableContrapartidaId": 3,
                                  "monto": 0.01,
                                  "motivo": "Ajuste mínimo"
                                }
                                """.formatted(key)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.monto").value(0.01));
    }

    @Test
    @DisplayName("POST /api/movimientos-fondo: rechaza monto 0, 3 decimales y campos obligatorios vacíos")
    void registrar_bordesInvalidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/movimientos-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": null,
                                  "tipo": null,
                                  "monto": 0.00,
                                  "motivo": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.tipo").exists())
                .andExpect(jsonPath("$.fieldErrors.monto").exists())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());

        mockMvc.perform(post("/api/movimientos-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "tipo": "APORTE",
                                  "monto": 10.123,
                                  "motivo": "Tres decimales"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.monto").exists());
    }

    @Test
    @DisplayName("POST /api/movimientos-fondo: mapea 409 ante conflicto de negocio")
    void registrar_conflicto_devuelve409() throws Exception {
        when(service.registrarMovimiento(any(), eq(usuario)))
                .thenThrow(BusinessException.conflict("Transferencia entre dos cajas físicas no permitida"));

        mockMvc.perform(post("/api/movimientos-fondo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "tipo": "TRANSFERENCIA",
                                  "cuentaFondoOrigenId": 1,
                                  "cuentaFondoDestinoId": 2,
                                  "monto": 100.00,
                                  "motivo": "Traspaso"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}