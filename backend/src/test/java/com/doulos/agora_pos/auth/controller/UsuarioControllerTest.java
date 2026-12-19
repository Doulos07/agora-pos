package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.usuario.CambiarPasswordRequest;
import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.UsuarioResponse;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.UsuarioService;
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

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock private UsuarioService service;
    private MockMvc mockMvc;
    private Usuario admin;

    @BeforeEach
    void setUp() {
        admin = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new UsuarioController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /api/usuarios: valida borde password (7 vs 8 vs 101), email y rolIds no vacío")
    void crear_bordesDeValidacion() throws Exception {
        UsuarioResponse resp = new UsuarioResponse(
                2L, "Juan", "juan@agora.local", true, OffsetDateTime.now(ZoneOffset.UTC), OffsetDateTime.now(ZoneOffset.UTC), Set.of("CAJERO")
        );
        when(service.crear(any(CrearUsuarioRequest.class))).thenReturn(resp);

        // Borde válido: password de 8 caracteres
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreCompleto": "Juan",
                                  "email": "juan@agora.local",
                                  "password": "12345678",
                                  "rolIds": [2]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        // Borde inválido: password de 7 caracteres, email inválido y rolIds vacío
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreCompleto": "   ",
                                  "email": "no-es-email",
                                  "password": "1234567",
                                  "rolIds": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombreCompleto").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.rolIds").exists());
    }

    @Test
    @DisplayName("PATCH /password, /activar y /desactivar: inyecta @AuthenticationPrincipal y valida longitud")
    void patchOperaciones_codigosHttp() throws Exception {
        mockMvc.perform(patch("/api/usuarios/2/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevaPassword\":\"" + "a".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nuevaPassword").exists());

        mockMvc.perform(patch("/api/usuarios/2/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevaPassword\":\"Nueva1234\"}"))
                .andExpect(status().isNoContent());
        verify(service).cambiarPassword(eq(2L), eq(new CambiarPasswordRequest("Nueva1234")));

        mockMvc.perform(patch("/api/usuarios/2/activar")).andExpect(status().isNoContent());
        verify(service).activar(2L);

        mockMvc.perform(patch("/api/usuarios/2/desactivar")).andExpect(status().isNoContent());
        verify(service).desactivar(2L, admin);
    }
}