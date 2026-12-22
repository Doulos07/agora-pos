package com.doulos.agora_pos.clientes.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.clientes.dto.cliente.ActualizarClienteRequest;
import com.doulos.agora_pos.clientes.dto.cliente.ClienteResponse;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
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
class ClienteServiceTest {

    @Mock private ClienteRepository clienteRepository;
    @Mock private ConfiguracionLocalService configuracionLocalService;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private ClienteService service;

    @Test
    @DisplayName("buscar: convierte texto vacío o espacios a null antes de consultar")
    void buscar_normalizaTextoBlanco() {
        when(clienteRepository.buscar(null, true, false)).thenReturn(List.of());
        when(clienteRepository.buscar("juan", false, true)).thenReturn(List.of());

        service.buscar("   ", true, false);
        service.buscar("  juan  ", false, true);

        verify(clienteRepository).buscar(null, true, false);
        verify(clienteRepository).buscar("juan", false, true);
    }

    @Test
    @DisplayName("RN-FIA-05: crear sin limiteCredito hereda limiteCreditoDefault del local")
    void crear_sinLimiteExplicito_usaDefaultDeConfiguracion() {
        CrearClienteRequest dto = new CrearClienteRequest("  38123456  ", "  Ana Pérez  ", "  ", null, null);
        when(clienteRepository.existsByDni("38123456")).thenReturn(false);
        when(configuracionLocalService.obtenerLimiteCreditoDefault()).thenReturn(new BigDecimal("15000.00"));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        ClienteResponse res = service.crear(dto);

        assertEquals(1L, res.id());
        assertEquals("38123456", res.dni());
        assertEquals("Ana Pérez", res.nombreCompleto());
        assertNull(res.telefono());
        assertEquals(0, new BigDecimal("15000.00").compareTo(res.limiteCredito()));
        assertEquals(0, new BigDecimal("15000.00").compareTo(res.creditoDisponible()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res.saldo()));
    }

    @Test
    @DisplayName("crear: acepta limiteCredito explícito en borde 0.00 y rechaza DNI duplicado con 409")
    void crear_limiteCeroYDuplicado() {
        CrearClienteRequest valido = new CrearClienteRequest("40111222", "Luis", "221400", "221401", BigDecimal.ZERO);
        when(clienteRepository.existsByDni("40111222")).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        ClienteResponse res = service.crear(valido);
        assertEquals(0, BigDecimal.ZERO.compareTo(res.limiteCredito()));
        verifyNoInteractions(configuracionLocalService);

        when(clienteRepository.existsByDni("40111222")).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.crear(valido));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("editar: actualiza datos válidos y rechaza DNI de otro cliente o límite negativo")
    void editar_particionesValidasEInvalidas() {
        Cliente existente = crearCliente(5L, "30111222", "1000.00", "0.00", true);
        when(clienteRepository.findById(5L)).thenReturn(Optional.of(existente));

        when(clienteRepository.existsByDniAndIdNot("30999888", 5L)).thenReturn(true);
        BusinessException exDup = assertThrows(BusinessException.class, () -> service.editar(
                5L, new ActualizarClienteRequest("30999888", "Nuevo", null, null, new BigDecimal("2000.00"))
        ));
        assertEquals(HttpStatus.CONFLICT, exDup.getStatus());

        when(clienteRepository.existsByDniAndIdNot("30111222", 5L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.editar(
                5L, new ActualizarClienteRequest("30111222", "Nuevo", null, null, new BigDecimal("-0.01"))
        ));

        ClienteResponse editado = service.editar(
                5L, new ActualizarClienteRequest(" 30111222 ", "  Nombre Editado  ", " 221500 ", " ", new BigDecimal("2500.5"))
        );
        assertEquals("Nombre Editado", editado.nombreCompleto());
        assertEquals("221500", editado.telefono());
        assertNull(editado.telefonoOpcional());
        assertEquals(new BigDecimal("2500.50"), editado.limiteCredito());
    }

    @Test
    @DisplayName("RN-FIA-02: cargarDeudaVenta permite alcanzar el límite exacto y rechaza 0.01 de exceso")
    void cargarDeudaVenta_casosLimiteDeCredito() {
        Cliente cliente = crearCliente(1L, "35000001", "1000.00", "400.00", true);
        when(clienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(cliente));

        // 400.00 + 600.01 = 1000.01 > 1000.00 -> 422
        BusinessException ex = assertThrows(BusinessException.class, () ->
                service.cargarDeudaVenta(1L, new BigDecimal("600.01"))
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
        assertEquals(0, new BigDecimal("400.00").compareTo(cliente.getSaldo()));

        // 400.00 + 600.00 = 1000.00 (borde exacto permitido)
        service.cargarDeudaVenta(1L, new BigDecimal("600.00"));
        assertEquals(0, new BigDecimal("1000.00").compareTo(cliente.getSaldo()));
    }

    @Test
    @DisplayName("cargarDeudaVenta: bloquea cliente inactivo con 422 y cliente inexistente con 404")
    void cargarDeudaVenta_clienteInactivoOInexistente() {
        when(clienteRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.cargarDeudaVenta(99L, new BigDecimal("10.00")));

        Cliente inactivo = crearCliente(2L, "35000002", "1000.00", "0.00", false);
        when(clienteRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(inactivo));
        BusinessException ex = assertThrows(BusinessException.class, () ->
                service.cargarDeudaVenta(2L, new BigDecimal("10.00"))
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
    }

    @Test
    @DisplayName("RN-FIA-03: acreditarSaldo permite dejar saldo negativo (a favor del cliente)")
    void acreditarSaldo_permiteSaldoAFavor() {
        Cliente cliente = crearCliente(1L, "35000003", "1000.00", "200.00", true);
        when(clienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(cliente));

        service.acreditarSaldo(1L, new BigDecimal("350.00"));

        assertEquals(0, new BigDecimal("-150.00").compareTo(cliente.getSaldo()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-0.01", "-50.00"})
    @DisplayName("cargarDeudaVenta y acreditarSaldo: rechazan montos <= 0 y null")
    void movimientosSaldo_montosInvalidos_lanzanIllegalArgument(String montoStr) {
        Cliente cliente = crearCliente(1L, "35000004", "1000.00", "0.00", true);
        when(clienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(cliente));
        BigDecimal monto = new BigDecimal(montoStr);

        assertThrows(IllegalArgumentException.class, () -> service.cargarDeudaVenta(1L, monto));
        assertThrows(IllegalArgumentException.class, () -> service.acreditarSaldo(1L, monto));
        assertThrows(IllegalArgumentException.class, () -> service.cargarDeudaVenta(1L, null));
        assertThrows(IllegalArgumentException.class, () -> service.acreditarSaldo(1L, null));
    }

    @Test
    @DisplayName("RN-FIA-06: desactivar bloquea con deuda positiva o saldo a favor negativo y permite en 0.00")
    void desactivar_casosLimiteDeSaldo() {
        Cliente conDeuda = crearCliente(1L, "111", "1000.00", "0.01", true);
        Cliente aFavor = crearCliente(2L, "222", "1000.00", "-0.01", true);
        Cliente enCero = crearCliente(3L, "333", "1000.00", "0.00", true);

        when(clienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(conDeuda));
        when(clienteRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(aFavor));
        when(clienteRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(enCero));
        when(clienteRepository.findById(3L)).thenReturn(Optional.of(enCero));

        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(1L)).getStatus());
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.desactivar(2L)).getStatus());

        service.desactivar(3L);
        assertFalse(enCero.isActivo());

        service.activar(3L);
        assertTrue(enCero.isActivo());
    }

    private Cliente crearCliente(Long id, String dni, String limite, String saldo, boolean activo) {
        return Cliente.builder()
                .id(id)
                .dni(dni)
                .nombreCompleto("Cliente " + id)
                .limiteCredito(new BigDecimal(limite))
                .saldo(new BigDecimal(saldo))
                .activo(activo)
                .build();
    }
}