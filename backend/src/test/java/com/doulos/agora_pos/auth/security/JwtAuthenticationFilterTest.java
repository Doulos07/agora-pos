package com.doulos.agora_pos.auth.security;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.JwtService;
import com.doulos.agora_pos.auth.service.UsuarioDetailsService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para {@link JwtAuthenticationFilter}.
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioDetailsService usuarioDetailsService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    @AfterEach
    void limpiarContextoSeguridad() {
        // Evita fugas de autenticación entre pruebas
        SecurityContextHolder.clearContext();
    }

    /**
     * Verifica que un JWT válido autentique al usuario en {@link SecurityContextHolder}.
     */
    @Test
    @DisplayName("Token Bearer válido autentica al usuario en SecurityContextHolder")
    void doFilter_tokenValido_autenticaUsuario() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setEmail("admin@agora.local");
        usuario.setActivo(true);
        usuario.setRoles(Set.of());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        request.addHeader("Authorization", "Bearer jwt.valido.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("jwt.valido.token")).thenReturn("admin@agora.local");
        when(usuarioDetailsService.loadUserByUsername("admin@agora.local")).thenReturn(usuario);
        when(jwtService.isTokenValid("jwt.valido.token", usuario)).thenReturn(true);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals(usuario, auth.getPrincipal());
        verify(filterChain).doFilter(request, response);
    }

    /**
     * Verifica que sin cabecera {@code Authorization} la petición siga sin autenticar.
     */
    @Test
    @DisplayName("Petición sin cabecera Authorization continúa sin autenticar")
    void doFilter_sinHeaderAuthorization_noAutentica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, usuarioDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    /**
     * Verifica que un token expirado o corrupto no rompa la cadena y delegue el 401.
     */
    @Test
    @DisplayName("Token inválido o expirado deja el contexto vacío y continúa")
    void doFilter_tokenExpiradoOAlterado_noAutenticaYContinua() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        request.addHeader("Authorization", "Bearer jwt.corrupto");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("jwt.corrupto")).thenThrow(new JwtException("Token expirado"));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("RN-SEG-03: usuario inactivo con JWT válido no autentica en SecurityContextHolder")
    void doFilter_usuarioInactivo_noAutentica() throws Exception {
        Usuario inactivo = new Usuario();
        inactivo.setEmail("baja@agora.local");
        inactivo.setActivo(false);
        inactivo.setRoles(Set.of());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        request.addHeader("Authorization", "Bearer jwt.valido.inactivo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("jwt.valido.inactivo")).thenReturn("baja@agora.local");
        when(usuarioDetailsService.loadUserByUsername("baja@agora.local")).thenReturn(inactivo);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService, never()).isTokenValid(any(), any());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Usuario inexistente tras cambio de email deja contexto vacío y continúa")
    void doFilter_usuarioNoEncontrado_noAutenticaYContinua() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        request.addHeader("Authorization", "Bearer jwt.email.viejo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("jwt.email.viejo")).thenReturn("viejo@agora.local");
        when(usuarioDetailsService.loadUserByUsername("viejo@agora.local"))
                .thenThrow(new UsernameNotFoundException("No encontrado"));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }
}