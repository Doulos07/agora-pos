package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaResponse;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.repository.CategoriaRepository;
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
class CategoriaServiceTest {

    @Mock private CategoriaRepository repository;
    @InjectMocks private CategoriaService service;

    @Test
    @DisplayName("listar: delega al método correcto según soloActivas")
    void listar_particionesSoloActivas() {
        when(repository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of());
        when(repository.findAllByOrderByNombreAsc()).thenReturn(List.of());

        service.listar(true);
        service.listar(false);

        verify(repository).findByActivoTrueOrderByNombreAsc();
        verify(repository).findAllByOrderByNombreAsc();
    }

    @Test
    @DisplayName("crear y editar: recorta espacios y rechaza duplicados con 409")
    void crearYEditar_unicidadYRecorte() {
        when(repository.existsByNombreIgnoreCase("Bebidas")).thenReturn(false);
        when(repository.save(any(Categoria.class))).thenAnswer(inv -> {
            Categoria c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CategoriaResponse creada = service.crear(new CategoriaRequest("  Bebidas  "));
        assertEquals("Bebidas", creada.nombre());

        when(repository.existsByNombreIgnoreCase("Bebidas")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.crear(new CategoriaRequest("Bebidas"))).getStatus());

        Categoria existente = Categoria.builder().id(1L).nombre("Bebidas").activo(true).build();
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.existsByNombreIgnoreCaseAndIdNot("Lácteos", 1L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.editar(1L, new CategoriaRequest("Lácteos"))).getStatus());
    }

    @Test
    @DisplayName("obtenerActiva: lanza 404 si no existe y 422 si está inactiva")
    void obtenerActiva_particiones() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.obtenerActiva(99L));

        Categoria inactiva = Categoria.builder().id(2L).nombre("Inactiva").activo(false).build();
        when(repository.findById(2L)).thenReturn(Optional.of(inactiva));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.obtenerActiva(2L)).getStatus());

        service.activar(2L);
        assertTrue(inactiva.isActivo());
        service.desactivar(2L);
        assertFalse(inactiva.isActivo());
    }
}