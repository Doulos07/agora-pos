package com.doulos.agora_pos.proveedores.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.dto.ProveedorResponse;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.repository.ProveedorRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProveedorServiceTest {

    @Mock
    private ProveedorRepository proveedorRepository;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private ProveedorService service;

    @Test
    @DisplayName("buscar: normaliza texto en blanco a null")
    void buscar_normalizaTexto() {
        when(proveedorRepository.buscar(null, true, false)).thenReturn(List.of());
        when(proveedorRepository.buscar("distri", false, true)).thenReturn(List.of());

        service.buscar("   ", true, false);
        service.buscar("  distri  ", false, true);

        verify(proveedorRepository).buscar(null, true, false);
        verify(proveedorRepository).buscar("distri", false, true);
    }

    @Test
    @DisplayName("crear: guarda con CUIT opcional normalizado y rechaza CUIT duplicado con 409")
    void crear_particionesDeCuit() {
        ProveedorRequest sinCuit = new ProveedorRequest("  Distribuidora Sur  ", "  ", "   ", " 221400 ", null);
        when(proveedorRepository.save(any(Proveedor.class))).thenAnswer(inv -> {
            Proveedor p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        ProveedorResponse res = service.crear(sinCuit);
        assertEquals(1L, res.id());
        assertEquals("Distribuidora Sur", res.razonSocial());
        assertNull(res.nombreFantasia());
        assertNull(res.cuit());
        assertEquals("221400", res.telefono());
        verify(proveedorRepository, never()).existsByCuit(any());

        ProveedorRequest conCuit = new ProveedorRequest("Otra SRL", null, "30712345678", "221500", null);
        when(proveedorRepository.existsByCuit("30712345678")).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.crear(conCuit));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("editar: actualiza datos válidos y rechaza CUIT duplicado de otro proveedor")
    void editar_validoYDuplicado() {
        Proveedor existente = crearProveedor(5L, "30111111111", "0.00", true);
        when(proveedorRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(proveedorRepository.existsByCuitAndIdNot("30222222222", 5L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.editar(
                5L, new ProveedorRequest("Edit", null, "30222222222", "221400", null)
        ));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());

        when(proveedorRepository.existsByCuitAndIdNot("30111111111", 5L)).thenReturn(false);
        ProveedorResponse editado = service.editar(
                5L, new ProveedorRequest("  Editada SA  ", "  Fantasía  ", " 30111111111 ", " 221999 ", "  ")
        );
        assertEquals("Editada SA", editado.razonSocial());
        assertEquals("Fantasía", editado.nombreFantasia());
        assertNull(editado.telefonoOpcional());
    }

    @Test
    @DisplayName("RN-COM-07: desactivar bloquea con saldo positivo o negativo y permite en 0.00")
    void desactivar_casosLimiteDeSaldo() {
        Proveedor conDeuda = crearProveedor(1L, null, "0.01", true);
        Proveedor aFavor = crearProveedor(2L, null, "-0.01", true);
        Proveedor enCero = crearProveedor(3L, null, "0.00", true);

        when(proveedorRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(conDeuda));
        when(proveedorRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(aFavor));
        when(proveedorRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(enCero));
        when(proveedorRepository.findById(3L)).thenReturn(Optional.of(enCero));

        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(1L)).getStatus());
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(2L)).getStatus());

        service.desactivar(3L);
        assertFalse(enCero.isActivo());

        service.activar(3L);
        assertTrue(enCero.isActivo());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-0.01"})
    @DisplayName("Proveedor: registrarDeuda y descontarDeuda rechazan montos <= 0 y proveedor inactivo")
    void entidadProveedor_validacionesDeDeuda(String montoStr) {
        Proveedor activo = crearProveedor(1L, null, "100.00", true);
        BigDecimal monto = new BigDecimal(montoStr);

        assertThrows(IllegalArgumentException.class, () -> activo.registrarDeuda(monto));
        assertThrows(IllegalArgumentException.class, () -> activo.descontarDeuda(monto));
        assertThrows(IllegalArgumentException.class, () -> activo.registrarDeuda(null));

        Proveedor inactivo = crearProveedor(2L, null, "0.00", false);
        BusinessException ex = assertThrows(BusinessException.class, () -> inactivo.registrarDeuda(new BigDecimal("50.00")));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
    }

    @Test
    @DisplayName("obtener y obtenerYBloquear: lanzan 404 si no existe")
    void obtener_inexistente_lanzaNotFound() {
        when(proveedorRepository.findById(99L)).thenReturn(Optional.empty());
        when(proveedorRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.obtener(99L));
        assertThrows(ResourceNotFoundException.class, () -> service.obtenerYBloquear(99L));
    }

    private Proveedor crearProveedor(Long id, String cuit, String saldo, boolean activo) {
        return Proveedor.builder()
                .id(id).razonSocial("Proveedor " + id).cuit(cuit)
                .telefono("2214000000").saldo(new BigDecimal(saldo)).activo(activo)
                .build();
    }
}