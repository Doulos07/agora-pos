package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.auth.dto.rol.RolRequest;
import com.doulos.agora_pos.auth.dto.rol.RolResponse;
import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.repository.PermisoRepository;
import com.doulos.agora_pos.auth.repository.RolRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RolServiceTest {

    @Mock private RolRepository rolRepository;
    @Mock private PermisoRepository permisoRepository;
    @Mock private AuditoriaService auditoriaService;
    @InjectMocks private RolService service;

    @Test
    @DisplayName("crearRol: normaliza nombre a mayúsculas, asigna permisos y rechaza duplicado (409) o permiso inexistente (422)")
    void crearRol_particionesValidasEInvalidas() {
        Permiso p1 = Permiso.builder().id(1L).codigo("ventas:crear").modulo("VENTAS").build();
        when(rolRepository.existsByNombreIgnoreCase("CAJERO")).thenReturn(false);
        when(permisoRepository.findAllById(Set.of(1L))).thenReturn(List.of(p1));
        when(rolRepository.save(any(Rol.class))).thenAnswer(inv -> {
            Rol r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        RolResponse creado = service.crearRol(new RolRequest("  cajero  ", "  ", Set.of(1L)));
        assertEquals(10L, creado.id());
        assertEquals("CAJERO", creado.nombre());
        assertNull(creado.descripcion());
        assertEquals(1, creado.permisos().size());

        // Nombre duplicado -> 409
        when(rolRepository.existsByNombreIgnoreCase("CAJERO")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.crearRol(new RolRequest("cajero", null, Set.of(1L)))).getStatus());

        // Algún permiso no existe -> 422
        when(rolRepository.existsByNombreIgnoreCase("SUPERVISOR")).thenReturn(false);
        when(permisoRepository.findAllById(Set.of(1L, 99L))).thenReturn(List.of(p1));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.crearRol(new RolRequest("supervisor", null, Set.of(1L, 99L)))).getStatus());
    }

    @Test
    @DisplayName("editarRol: impide renombrar SUPERADMIN (409) y permite editar sus permisos manteniendo el nombre")
    void editarRol_proteccionSuperadmin() {
        Permiso p1 = Permiso.builder().id(1L).codigo("usuarios:gestionar").modulo("AUTH").build();
        Rol superadmin = Rol.builder().id(1L).nombre("SUPERADMIN").permisos(new HashSet<>(Set.of(p1))).build();
        when(rolRepository.findWithPermisosById(1L)).thenReturn(Optional.of(superadmin));

        // Renombrar SUPERADMIN -> 409
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.editarRol(1L, new RolRequest("ADMIN", null, Set.of(1L)))).getStatus());

        // Quitar permiso usuarios:gestionar a SUPERADMIN -> 409
        Permiso p2 = Permiso.builder().id(2L).codigo("ventas:crear").modulo("VENTAS").build();
        when(rolRepository.existsByNombreIgnoreCaseAndIdNot("SUPERADMIN", 1L)).thenReturn(false);
        when(permisoRepository.findAllById(Set.of(2L))).thenReturn(List.of(p2));
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.editarRol(1L, new RolRequest("SUPERADMIN", null, Set.of(2L)))).getStatus());

        // Mantener nombre y usuarios:gestionar -> OK
        when(permisoRepository.findAllById(Set.of(1L))).thenReturn(List.of(p1));
        RolResponse editado = service.editarRol(1L, new RolRequest("superadmin", "Rol raíz", Set.of(1L)));
        assertEquals("SUPERADMIN", editado.nombre());
        assertEquals("Rol raíz", editado.descripcion());
    }

    @Test
    @DisplayName("obtenerRol y obtenerRolesPorIds: validan 404 y 422 ante IDs faltantes")
    void busquedas_casosDeError() {
        when(rolRepository.findWithPermisosById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.obtenerRol(99L));

        when(rolRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(Rol.builder().id(1L).nombre("CAJERO").build()));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.obtenerRolesPorIds(Set.of(1L, 2L))).getStatus());
    }
}