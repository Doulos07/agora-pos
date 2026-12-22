package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import jakarta.persistence.EntityNotFoundException;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SesionCajaControllerTest {

    @Mock
    private SesionCajaService sesionCajaService;

    private MockMvc mockMvc;
    private Usuario usuarioAutenticado;

    @BeforeEach
    void setUp() {
        usuarioAutenticado = Usuario.builder()
                .id(1L)
                .nombreCompleto("Cajero Test")
                .email("cajero@agora.local")
                .passwordHash("hash")
                .activo(true)
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuarioAutenticado, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new SesionCajaController(sesionCajaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /abrir: DTO válido responde 201 y oculta efectivoEsperado (arqueo ciego)")
    void abrir_dtoValido_devuelve201SinEfectivoEsperado() throws Exception {
        SesionCajaOperativaResponse respuesta = new SesionCajaOperativaResponse(
                15L, 1L, "Caja 1", "Cajero Test",
                new BigDecimal("500.00"), null, EstadoCaja.ABIERTA,
                OffsetDateTime.now(ZoneOffset.UTC), null
        );
        when(sesionCajaService.abrirSesion(any(CrearSesionCajaRequest.class), eq(usuarioAutenticado)))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cajaId": 1,
                                  "montoInicial": 500.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.efectivoEsperado").doesNotExist())
                .andExpect(jsonPath("$.diferencia").doesNotExist());

        verify(sesionCajaService).abrirSesion(
                new CrearSesionCajaRequest(1L, new BigDecimal("500.00")), usuarioAutenticado
        );
    }

    @Test
    @DisplayName("POST /abrir: monto negativo o cajaId nulo responden 400 con fieldErrors")
    void abrir_dtoInvalido_devuelve400() throws Exception {
        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cajaId": null,
                                  "montoInicial": -10.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.cajaId").exists())
                .andExpect(jsonPath("$.fieldErrors.montoInicial").exists());
    }

    @Test
    @DisplayName("POST /abrir: desfasaje contra el fondo devuelve 422")
    void abrir_desfasajeFondo_devuelve422() throws Exception {
        when(sesionCajaService.abrirSesion(any(), eq(usuarioAutenticado)))
                .thenThrow(BusinessException.unprocessable("El monto inicial no coincide con el saldo del fondo"));

        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajaId\": 1, \"montoInicial\": 100.00}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    @DisplayName("POST /{id}/cerrar: efectivoDeclarado negativo responde 400")
    void cerrar_montoNegativo_devuelve400() throws Exception {
        mockMvc.perform(post("/api/sesiones-caja/15/cerrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"efectivoDeclarado\": -1.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.efectivoDeclarado").exists());
    }

    @Test
    @DisplayName("POST /{id}/cerrar: DTO válido devuelve 200 con vista operativa")
    void cerrar_dtoValido_devuelve200() throws Exception {
        SesionCajaOperativaResponse respuesta = new SesionCajaOperativaResponse(
                15L, 1L, "Caja 1", "Cajero Test",
                new BigDecimal("500.00"), new BigDecimal("500.00"), EstadoCaja.CERRADA,
                OffsetDateTime.now(ZoneOffset.UTC).minusHours(4), OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(sesionCajaService.cerrarSesion(eq(15L), any(CerrarSesionCajaRequest.class), eq(usuarioAutenticado)))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/sesiones-caja/15/cerrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"efectivoDeclarado\": 500.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.efectivoEsperado").doesNotExist());
    }

    @Test
    @DisplayName("GET /activa: sin sesión abierta devuelve 404")
    void obtenerMiSesionActiva_inexistente_devuelve404() throws Exception {
        when(sesionCajaService.buscarSesionActivaPorUsuario(usuarioAutenticado))
                .thenThrow(new EntityNotFoundException("El usuario no cuenta con sesión de caja abierta"));

        mockMvc.perform(get("/api/sesiones-caja/activa"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /{id}: vista admin devuelve efectivoEsperado y diferencia")
    void buscarDetalle_devuelve200ConArqueoCompleto() throws Exception {
        SesionCajaAdminResponse admin = new SesionCajaAdminResponse(
                15L, 1L, "Caja 1", "Cajero Test", "Cajero Test",
                new BigDecimal("500.00"), new BigDecimal("1000.00"),
                new BigDecimal("950.00"), new BigDecimal("-50.00"),
                EstadoCaja.CERRADA,
                OffsetDateTime.now(ZoneOffset.UTC).minusHours(4),
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(sesionCajaService.buscarDetalleAdmin(15L)).thenReturn(admin);

        mockMvc.perform(get("/api/sesiones-caja/15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.efectivoEsperado").value(1000.00))
                .andExpect(jsonPath("$.efectivoDeclarado").value(950.00))
                .andExpect(jsonPath("$.diferencia").value(-50.00));
    }

    @Test
    @DisplayName("GET /api/sesiones-caja: pasa filtros de auditoría y responde 200")
    void listarHistorial_conFiltros_devuelve200() throws Exception {
        SesionCajaAdminResponse item = new SesionCajaAdminResponse(
                15L, 1L, "Caja 1", "Cajero Test", "Cajero Test",
                new BigDecimal("500.00"), new BigDecimal("1000.00"),
                new BigDecimal("950.00"), new BigDecimal("-50.00"),
                EstadoCaja.CERRADA, OffsetDateTime.now(ZoneOffset.UTC).minusHours(4), OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(sesionCajaService.listarHistorialAdmin(1L, EstadoCaja.CERRADA, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 22)))
                .thenReturn(List.of(item));

        mockMvc.perform(get("/api/sesiones-caja")
                        .param("cajaId", "1")
                        .param("estado", "CERRADA")
                        .param("desde", "2026-12-01")
                        .param("hasta", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(15))
                .andExpect(jsonPath("$[0].diferencia").value(-50.00));
    }
}