package com.doulos.agora_pos.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba de integración de extremo a extremo del módulo {@code auth} contra {@code agora_test_db}.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Ciclo normal: login -> /me -> refresh -> logout sobre sesión activa")
    void cicloCompletoAutenticacion_contraPostgresTest_funcionaDePuntaAPunta() throws Exception {
        // 1. Login inicial
        String loginResponse = ejecutarLogin("admin@agora.local", "password");
        String accessToken = JsonPath.read(loginResponse, "$.accessToken");
        String refreshToken1 = JsonPath.read(loginResponse, "$.refreshToken");

        // 2. Consulta de perfil autenticado en /me
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@agora.local"))
                .andExpect(jsonPath("$.roles[0]").value("SUPERADMIN"));

        // 3. Rotación del Refresh Token
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String refreshToken2 = JsonPath.read(
                refreshResult.getResponse().getContentAsString(),
                "$.refreshToken"
        );

        // 4. Logout revoca la sesión activa actual
        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken2 + "\"}"))
                .andExpect(status().isNoContent());

        // 5. Intentar refrescar tras el logout debe fallar con 401
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshToken2 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("RN-SEG-06: reusar un refresh token revocado cierra todas las sesiones activas")
    void refresh_reusoDeTokenRevocado_revocaTodasLasSesionesActivas() throws Exception {
        // Abre dos sesiones simultáneas del mismo usuario
        String sesionA = ejecutarLogin("admin@agora.local", "password");
        String refreshA1 = JsonPath.read(sesionA, "$.refreshToken");

        String sesionB = ejecutarLogin("admin@agora.local", "password");
        String refreshB1 = JsonPath.read(sesionB, "$.refreshToken");

        // Rota sesión A (refreshA1 queda revocado y nace refreshA2)
        MvcResult rotacion = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshA1 + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String refreshA2 = JsonPath.read(rotacion.getResponse().getContentAsString(), "$.refreshToken");

        // Reusar refreshA1 dispara RN-SEG-06 y responde 401
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshA1 + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Tanto la sesión rotada (A2) como la sesión paralela (B1) quedan revocadas
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshA2 + "\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"" + refreshB1 + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String ejecutarLogin(String email, String password) throws Exception {
        String loginJson = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        return result.getResponse().getContentAsString();
    }

    /**
     * Verifica que {@code GET /api/auth/me} sin token responda {@code 401} en JSON.
     */
    @Test
    @DisplayName("GET /api/auth/me sin token responde 401 JSON")
    void me_sinToken_responde401Json() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/auth/me"));
    }
}