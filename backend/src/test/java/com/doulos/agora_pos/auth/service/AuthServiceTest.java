package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auth.dto.auth.AuthResponse;
import com.doulos.agora_pos.auth.dto.auth.LoginRequest;
import com.doulos.agora_pos.auth.dto.auth.RefreshTokenRequest;
import com.doulos.agora_pos.auth.dto.auth.UsuarioActualResponse;
import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.entity.UsuarioSesion;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.auth.repository.UsuarioSesionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de lógica de negocio para {@link AuthService}.
 * <p>
 * Valida emisión de tokens, persistencia del hash SHA-256, rotación de un solo uso
 * con expiración absoluta, revocación en logout y armado del perfil {@code /me}.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UsuarioSesionRepository usuarioSesionRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private Usuario usuarioAdmin;

    @BeforeEach
    void setUp() {
        Permiso permisoVenta = new Permiso();
        permisoVenta.setId(1L);
        permisoVenta.setCodigo("VENTA_CREAR");
        permisoVenta.setModulo("VENTAS");

        Rol rolAdmin = new Rol();
        rolAdmin.setId(1L);
        rolAdmin.setNombre("ADMIN");
        rolAdmin.setPermisos(Set.of(permisoVenta));

        usuarioAdmin = new Usuario();
        usuarioAdmin.setId(1L);
        usuarioAdmin.setNombreCompleto("Administrador Ágora");
        usuarioAdmin.setEmail("admin@agora.local");
        usuarioAdmin.setPasswordHash("$2a$10$hashDePrueba");
        usuarioAdmin.setActivo(true);
        usuarioAdmin.setRoles(Set.of(rolAdmin));
    }

    /**
     * Comprueba que un login exitoso devuelva ambos tokens y persista únicamente
     * el hash SHA-256 de 64 caracteres en {@code sesiones_usuario}.
     */
    @Test
    @DisplayName("authenticate: credenciales válidas emiten tokens y guardan hash SHA-256")
    void authenticate_credencialesValidas_devuelveTokensYGuardaHash() {
        LoginRequest request = new LoginRequest("admin@agora.local", "password");
        Authentication auth = new UsernamePasswordAuthenticationToken(usuarioAdmin, null, usuarioAdmin.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateAccessToken(usuarioAdmin)).thenReturn("jwt.access.token");

        AuthResponse response = authService.authenticate(request, "PostmanRuntime/7.43", "127.0.0.1");

        assertEquals("jwt.access.token", response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("Bearer", response.tokenType());

        ArgumentCaptor<UsuarioSesion> sesionCaptor = ArgumentCaptor.forClass(UsuarioSesion.class);
        verify(usuarioSesionRepository).save(sesionCaptor.capture());

        UsuarioSesion sesionGuardada = sesionCaptor.getValue();
        assertEquals(64, sesionGuardada.getTokenHash().length());
        assertNotEquals(response.refreshToken(), sesionGuardada.getTokenHash());
        assertNull(sesionGuardada.getRevocadoEn());
    }

    /**
     * Comprueba que ante credenciales inválidas se propague {@link BadCredentialsException}
     * sin crear ninguna sesión en base de datos.
     */
    @Test
    @DisplayName("authenticate: credenciales incorrectas lanzan BadCredentialsException")
    void authenticate_credencialesIncorrectas_lanzaBadCredentials() {
        LoginRequest request = new LoginRequest("admin@agora.local", "incorrecta");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Credenciales inválidas"));

        assertThrows(BadCredentialsException.class,
                () -> authService.authenticate(request, "Mozilla/5.0", "127.0.0.1"));

        verify(usuarioSesionRepository, never()).save(any());
    }

    /**
     * Comprueba la rotación de Refresh Token: revoca el actual y emite uno nuevo
     * conservando la fecha de expiración absoluta original.
     */
    @Test
    @DisplayName("refresh: token activo se revoca y genera nueva sesión conservando expiraEn")
    void refresh_tokenValido_rotaTokenYConservaExpiracionAbsoluta() {
        OffsetDateTime expiracionOriginal = OffsetDateTime.now(ZoneOffset.UTC).plusDays(5);

        UsuarioSesion sesionActual = new UsuarioSesion();
        sesionActual.setId(10L);
        sesionActual.setUsuario(usuarioAdmin);
        sesionActual.setTokenHash("hashAnterior");
        sesionActual.setExpiraEn(expiracionOriginal);

        when(usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(anyString()))
                .thenReturn(Optional.of(sesionActual));
            when(jwtService.generateAccessToken(usuarioAdmin)).thenReturn("nuevo.jwt.token");

        AuthResponse response = authService.refresh(
                new RefreshTokenRequest("550e8400-e29b-41d4-a716-446655440000"),
                "Mozilla/5.0",
                "192.168.1.50"
        );

        assertEquals("nuevo.jwt.token", response.accessToken());
        assertNotNull(sesionActual.getRevocadoEn());

        ArgumentCaptor<UsuarioSesion> captor = ArgumentCaptor.forClass(UsuarioSesion.class);
        verify(usuarioSesionRepository, times(2)).save(captor.capture());

        UsuarioSesion nuevaSesion = captor.getAllValues().get(1);
        assertEquals(expiracionOriginal, nuevaSesion.getExpiraEn());
        assertNull(nuevaSesion.getRevocadoEn());
    }

    /**
     * Comprueba que intentar reutilizar un Refresh Token ya revocado (o inexistente)
     * lance {@link ResponseStatusException} con estado {@code 401 Unauthorized}.
     */
    @Test
    @DisplayName("refresh: token revocado o inexistente responde 401 Unauthorized")
    void refresh_tokenRevocadoOInexistente_lanzaUnauthorized() {
        when(usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.refresh(new RefreshTokenRequest("token-reutilizado"), null, null));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    /**
     * Comprueba que un Refresh Token activo pero vencido en {@code expiraEn}
     * sea rechazado con {@code 401 Unauthorized}.
     */
    @Test
    @DisplayName("refresh: token expirado responde 401 Unauthorized")
    void refresh_tokenExpirado_lanzaUnauthorized() {
        UsuarioSesion sesionExpirada = new UsuarioSesion();
        sesionExpirada.setUsuario(usuarioAdmin);
        sesionExpirada.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).minusSeconds(10));

        when(usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(anyString()))
                .thenReturn(Optional.of(sesionExpirada));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.refresh(new RefreshTokenRequest("token-expirado"), null, null));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    /**
     * Comprueba que {@code logout} registre la marca temporal {@code revocadoEn} en una sesión abierta.
     */
    @Test
    @DisplayName("logout: revoca una sesión activa")
    void logout_sesionActiva_marcaRevocadoEn() {
        UsuarioSesion sesionActiva = new UsuarioSesion();
        sesionActiva.setUsuario(usuarioAdmin);
        sesionActiva.setExpiraEn(OffsetDateTime.now(ZoneOffset.UTC).plusDays(6));

        when(usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(anyString()))
                .thenReturn(Optional.of(sesionActiva));

        authService.logout(new RefreshTokenRequest("token-activo"));

        assertNotNull(sesionActiva.getRevocadoEn());
        verify(usuarioSesionRepository).save(sesionActiva);
    }

    /**
     * Comprueba que {@code logout} sea idempotente si el token ya estaba revocado o no existe.
     */
    @Test
    @DisplayName("logout: token ya revocado o inexistente finaliza sin error")
    void logout_tokenInexistenteORevocado_noLanzaExcepcion() {
        when(usuarioSesionRepository.findByTokenHashAndRevocadoEnIsNull(anyString()))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> authService.logout(new RefreshTokenRequest("token-ya-cerrado")));
        verify(usuarioSesionRepository, never()).save(any());
    }

    /**
     * Comprueba que {@code obtenerPerfilActual} extraiga roles y permisos para {@code GET /api/auth/me}.
     */
    @Test
    @DisplayName("obtenerPerfilActual: devuelve datos, roles y permisos del usuario")
    void obtenerPerfilActual_usuarioConPermisos_mapeaDtoCorrectamente() {
        UsuarioActualResponse perfil = authService.obtenerPerfilActual(usuarioAdmin);

        assertEquals(1L, perfil.id());
        assertEquals("Administrador Ágora", perfil.nombreCompleto());
        assertEquals("admin@agora.local", perfil.email());
        assertTrue(perfil.activo());
        assertEquals(Set.of("ADMIN"), perfil.roles());
        assertEquals(Set.of("VENTA_CREAR"), perfil.permisos());
    }
}