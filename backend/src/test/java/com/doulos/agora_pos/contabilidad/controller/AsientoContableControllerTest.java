package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.LineaAsientoResponse;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AsientoContableControllerTest {

    @Mock
    private AsientoContableService asientoContableService;

    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new AsientoContableController(asientoContableService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /api/contabilidad/asientos: asiento válido responde 201")
    void crearManual_valido_devuelve201() throws Exception {
        AsientoContableDetailResponse respuesta = new AsientoContableDetailResponse(
                10L, "Aporte inicial", OffsetDateTime.now(ZoneOffset.UTC), "Admin",
                List.of(
                        new LineaAsientoResponse(1L, 1L, "1.1.01", "Caja", new BigDecimal("500.00"), BigDecimal.ZERO),
                        new LineaAsientoResponse(2L, 2L, "3.1.01", "Capital", BigDecimal.ZERO, new BigDecimal("500.00"))
                )
        );
        when(asientoContableService.crearAsientoManual(any(CrearAsientoContableRequest.class), eq(usuario)))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/contabilidad/asientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Aporte inicial",
                                  "lineas": [
                                    {"cuentaContableId": 1, "debe": 500.00, "haber": 0},
                                    {"cuentaContableId": 2, "debe": 0, "haber": 500.00}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.lineas.length()").value(2));
    }

    @Test
    @DisplayName("POST /api/contabilidad/asientos: menos de 2 líneas o descripción vacía responden 400")
    void crearManual_dtoInvalido_devuelve400() throws Exception {
        mockMvc.perform(post("/api/contabilidad/asientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "   ",
                                  "lineas": [
                                    {"cuentaContableId": 1, "debe": -10, "haber": 0}
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.descripcion").exists())
                .andExpect(jsonPath("$.fieldErrors.lineas").exists());
    }

    @Test
    @DisplayName("POST /api/contabilidad/asientos: cuenta de submayor devuelve 409 Conflict")
    void crearManual_submayor_devuelve409() throws Exception {
        when(asientoContableService.crearAsientoManual(any(), eq(usuario)))
                .thenThrow(new IllegalStateException("La cuenta pertenece a un submayor"));

        mockMvc.perform(post("/api/contabilidad/asientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Prohibido",
                                  "lineas": [
                                    {"cuentaContableId": 1, "debe": 100.00, "haber": 0},
                                    {"cuentaContableId": 2, "debe": 0, "haber": 100.00}
                                  ]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}