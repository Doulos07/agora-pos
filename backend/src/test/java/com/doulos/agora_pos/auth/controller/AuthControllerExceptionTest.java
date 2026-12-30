package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.auth.UsuarioActualResponse;
import com.doulos.agora_pos.auth.dto.auth.AuthResponse;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.AuthService;
import com.doulos.agora_pos.auth.service.UsuarioService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de capa web para {@link AuthController} y {@link GlobalExceptionHandler}.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerExceptionTest {

    private MockMvc mockMvc;

    @Mock
    private AuthService authService;

    @Mock
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        AuthController controller = new AuthController(authService, usuarioService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Verifica que campos vacíos en login respondan {@code 400} con {@code fieldErrors}.
     */
    @Test
    @DisplayName("POST /api/auth/login: datos inválidos responden 400 con fieldErrors")
    void login_datosVacios_responde400ConFieldErrors() throws Exception {
        String bodyInvalido = """
                {
                  "email": "",
                  "password": ""
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/auth/login"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    /**
     * Verifica que un JSON sintácticamente inválido responda {@code 400 Bad Request}.
     */
    @Test
    @DisplayName("POST /api/auth/login: JSON mal formado responde 400")
    void login_jsonMalFormado_responde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ email: sin-comillas }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El cuerpo JSON es inválido o tiene tipos de datos incorrectos"));
    }

    /**
     * Verifica que {@link BadCredentialsException} responda {@code 401 Unauthorized} en JSON.
     */
    @Test
    @DisplayName("POST /api/auth/login: credenciales incorrectas responden 401")
    void login_credencialesIncorrectas_responde401() throws Exception {
        when(authService.authenticate(any(), any(), any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        String body = """
                {
                  "email": "admin@agora.local",
                  "password": "incorrecta"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Email o contraseña incorrectos"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    /**
     * Verifica que un Refresh Token inválido o revocado responda {@code 401 Unauthorized}.
     */
    @Test
    @DisplayName("POST /api/auth/refresh: token inválido responde 401")
    void refresh_tokenInvalido_responde401() throws Exception {
        when(authService.refresh(any(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expirado o revocado"));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"token-invalido\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Refresh token expirado o revocado"));
    }

    /**
     * Verifica que {@code POST /api/auth/logout} responda {@code 204 No Content}.
     */
    @Test
    @DisplayName("POST /api/auth/logout: cierra sesión y responde 204")
    void logout_tokenValido_responde204() throws Exception {
        doNothing().when(authService).logout(any());

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"token-valido\"}"))
                .andExpect(status().isNoContent());
    }

    /**
     * Verifica que {@code GET /api/auth/me} devuelva {@code 200 OK} con el perfil.
     */
    @Test
    @DisplayName("GET /api/auth/me: devuelve perfil del usuario autenticado")
    void me_usuarioAutenticado_responde200ConPerfil() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("admin@agora.local");

        // Simula el usuario autenticado cargado por JwtAuthenticationFilter
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, Set.of())
        );

        when(authService.obtenerPerfilActual(usuario)).thenReturn(
                new UsuarioActualResponse(1L, "Administrador Ágora", "admin@agora.local", true, Set.of("ADMIN"), Set.of("VENTA_CREAR"))
        );

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@agora.local"))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"));
    }

    @Test
    @DisplayName("POST /api/auth/login: toma la primera IP de X-Forwarded-For")
    void login_conXForwardedFor_extraePrimeraIp() throws Exception {
        when(authService.authenticate(any(), any(), eq("203.0.113.10"))).thenReturn(
                new AuthResponse("access", "refresh", "Bearer", 1L, "Admin", "admin@agora.local", Set.of("SUPERADMIN"))
        );

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "203.0.113.10, 10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@agora.local\",\"password\":\"password\"}"))
                .andExpect(status().isOk());
    }

}