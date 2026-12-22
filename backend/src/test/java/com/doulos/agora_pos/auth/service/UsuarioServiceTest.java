package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.auth.dto.usuario.ActualizarUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.CambiarPasswordRequest;
import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.UsuarioResponse;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.auth.repository.UsuarioSesionRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private UsuarioSesionRepository usuarioSesionRepository;
    @Mock private RolService rolService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks private UsuarioService service;

    private Rol rolSuperadmin;
    private Rol rolCajero;
    private Usuario admin;

    @BeforeEach
    void setUp() {
        rolSuperadmin = Rol.builder().id(1L).nombre("SUPERADMIN").build();
        rolCajero = Rol.builder().id(2L).nombre("CAJERO").build();
        admin = Usuario.builder()
                .id(1L).nombreCompleto("Admin").email("admin@agora.local")
                .passwordHash("hash").activo(true).roles(new HashSet<>(Set.of(rolSuperadmin)))
                .build();
    }

    @Test
    @DisplayName("crear: hashea contraseña, normaliza email y rechaza email duplicado (409)")
    void crear_validoYDuplicado() {
        CrearUsuarioRequest dto = new CrearUsuarioRequest("  Juan Cajero  ", "  JUAN@AGORA.LOCAL  ", "Secreta123", Set.of(2L));
        when(usuarioRepository.existsByEmailIgnoreCase("juan@agora.local")).thenReturn(false);
        when(rolService.obtenerRolesPorIds(Set.of(2L))).thenReturn(Set.of(rolCajero));
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });

        UsuarioResponse res = service.crear(dto);
        assertEquals(5L, res.id());
        assertEquals("juan@agora.local", res.email());
        assertEquals("Juan Cajero", res.nombreCompleto());
        assertEquals(Set.of("CAJERO"), res.roles());

        when(usuarioRepository.existsByEmailIgnoreCase("juan@agora.local")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.crear(dto)).getStatus());
    }

    @Test
    @DisplayName("editar: impide quitar SUPERADMIN al último administrador activo y permite si hay más de uno")
    void editar_proteccionUltimoSuperadmin() {
        when(usuarioRepository.findWithRolesAndPermisosById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("admin@agora.local", 1L)).thenReturn(false);
        when(rolService.obtenerRolesPorIds(Set.of(2L))).thenReturn(Set.of(rolCajero));

        // Solo queda 1 SUPERADMIN activo -> 409
        when(usuarioRepository.countByActivoTrueAndRolesNombre("SUPERADMIN")).thenReturn(1L);
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () ->
                service.editar(1L, new ActualizarUsuarioRequest("Admin", "admin@agora.local", Set.of(2L)))
        ).getStatus());

        // Hay 2 SUPERADMIN activos -> permite quitarle el rol
        when(usuarioRepository.countByActivoTrueAndRolesNombre("SUPERADMIN")).thenReturn(2L);
        UsuarioResponse res = service.editar(1L, new ActualizarUsuarioRequest("Admin Cajero", "admin@agora.local", Set.of(2L)));
        assertEquals(Set.of("CAJERO"), res.roles());
    }

    @Test
    @DisplayName("cambiarPassword: codifica nueva contraseña y revoca todas las sesiones activas")
    void cambiarPassword_revocaSesionesActivas() {
        when(usuarioRepository.findWithRolesAndPermisosById(1L)).thenReturn(Optional.of(admin));
        when(passwordEncoder.encode("NuevaClave123")).thenReturn("$2a$nuevoHash");

        service.cambiarPassword(1L, new CambiarPasswordRequest("NuevaClave123"));

        assertEquals("$2a$nuevoHash", admin.getPasswordHash());
        verify(usuarioSesionRepository).revocarTodasActivasPorUsuario(eq(1L), any());
    }

    @Test
    @DisplayName("RN-SEG-03: desactivar bloquea auto-baja, bloquea último SUPERADMIN y revoca sesiones al dar de baja")
    void desactivar_reglasDeSeguridad() {
        // Auto-desactivación -> 409
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(1L, admin)).getStatus());

        Usuario otroAdmin = Usuario.builder()
                .id(2L).nombreCompleto("Otro Admin").email("otro@agora.local")
                .activo(true).roles(new HashSet<>(Set.of(rolSuperadmin))).build();
        when(usuarioRepository.findWithRolesAndPermisosById(2L)).thenReturn(Optional.of(otroAdmin));

        // Último SUPERADMIN activo -> 409
        when(usuarioRepository.countByActivoTrueAndRolesNombre("SUPERADMIN")).thenReturn(1L);
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(2L, admin)).getStatus());

        // Con más de un SUPERADMIN -> desactiva y revoca sesiones
        when(usuarioRepository.countByActivoTrueAndRolesNombre("SUPERADMIN")).thenReturn(2L);
        service.desactivar(2L, admin);
        assertFalse(otroAdmin.isActivo());
        verify(usuarioSesionRepository).revocarTodasActivasPorUsuario(eq(2L), any());

        service.activar(2L);
        assertTrue(otroAdmin.isActivo());
    }

    @Test
    @DisplayName("obtener: lanza 404 si el usuario no existe")
    void obtener_inexistente_lanza404() {
        when(usuarioRepository.findWithRolesAndPermisosById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.obtener(99L));
    }
}