package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias para {@link UsuarioDetailsService}.
 */
@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    @DisplayName("Debe cargar el usuario con roles y permisos cuando el email existe")
    void loadUserByUsername_usuarioExiste_devuelveUserDetails() {
        Usuario usuario = new Usuario();
        usuario.setEmail("admin@agora.local");
        usuario.setActivo(true);

        // Stub con el método exacto del repositorio
        when(usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local"))
                .thenReturn(Optional.of(usuario));

        UserDetails result = usuarioDetailsService.loadUserByUsername("admin@agora.local");

        assertEquals("admin@agora.local", result.getUsername());
    }

    @Test
    @DisplayName("Debe lanzar UsernameNotFoundException cuando el email no existe")
    void loadUserByUsername_usuarioNoExiste_lanzaExcepcion() {
        when(usuarioRepository.findByEmailWithRolesAndPermisos("inexistente@agora.local"))
                .thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> usuarioDetailsService.loadUserByUsername("inexistente@agora.local"));
    }
}