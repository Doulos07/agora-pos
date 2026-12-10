package com.doulos.agora_pos.auth.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias para {@link JwtAuthenticationEntryPoint} y {@link JwtAccessDeniedHandler}.
 */
class SecurityHandlersTest {

    /**
     * Verifica que {@link JwtAuthenticationEntryPoint} devuelva {@code 401} en JSON.
     */
    @Test
    @DisplayName("JwtAuthenticationEntryPoint escribe respuesta 401 en JSON")
    void entryPoint_peticionSinAutenticar_escribe401Json() throws Exception {
        JwtAuthenticationEntryPoint entryPoint = new JwtAuthenticationEntryPoint();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new InsufficientAuthenticationException("Sin token"));

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        assertTrue(response.getContentAsString().contains("\"status\": 401"));
        assertTrue(response.getContentAsString().contains("\"/api/auth/me\""));
    }

    /**
     * Verifica que {@link JwtAccessDeniedHandler} devuelva {@code 403} en JSON.
     */
    @Test
    @DisplayName("JwtAccessDeniedHandler escribe respuesta 403 en JSON")
    void accessDeniedHandler_sinPermisos_escribe403Json() throws Exception {
        JwtAccessDeniedHandler handler = new JwtAccessDeniedHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/usuarios");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("Permisos insuficientes"));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        assertTrue(response.getContentAsString().contains("\"status\": 403"));
        assertTrue(response.getContentAsString().contains("\"/api/usuarios\""));
    }
}