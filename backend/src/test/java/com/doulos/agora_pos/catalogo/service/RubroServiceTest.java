package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroResponse;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.repository.RubroRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RubroServiceTest {

    @Mock private RubroRepository repository;
    @InjectMocks private RubroService service;

    @Test
    @DisplayName("listar, crear y editar: valida filtros, recorte y duplicados 409")
    void crudYUnicidad() {
        when(repository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of());
        when(repository.findAllByOrderByNombreAsc()).thenReturn(List.of());
        service.listar(true);
        service.listar(false);

        when(repository.existsByNombreIgnoreCase("Almacén")).thenReturn(false);
        when(repository.save(any(Rubro.class))).thenAnswer(inv -> {
            Rubro r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });

        RubroResponse creado = service.crear(new RubroRequest("  Almacén  "));
        assertEquals("Almacén", creado.nombre());

        when(repository.existsByNombreIgnoreCase("Almacén")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.crear(new RubroRequest("Almacén"))).getStatus());

        Rubro existente = Rubro.builder().id(1L).nombre("Almacén").activo(true).build();
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.existsByNombreIgnoreCaseAndIdNot("Limpieza", 1L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.editar(1L, new RubroRequest("Limpieza"))).getStatus());
    }

    @Test
    @DisplayName("obtenerActivo: lanza 404 si no existe y 422 si está inactivo")
    void obtenerActivo_particiones() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.obtenerActivo(99L));

        Rubro inactivo = Rubro.builder().id(2L).nombre("Baja").activo(false).build();
        when(repository.findById(2L)).thenReturn(Optional.of(inactivo));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.obtenerActivo(2L)).getStatus());

        service.activar(2L);
        assertTrue(inactivo.isActivo());
        service.desactivar(2L);
        assertFalse(inactivo.isActivo());
    }
}