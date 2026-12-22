package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.caja.dto.medioPago.ActualizarMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.MedioPagoResponse;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedioPagoServiceTest {

    @Mock private MedioPagoRepository medioPagoRepository;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private CajaService cajaService;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private MedioPagoService service;

    private CuentaFondo fondoBanco;
    private CuentaFondo fondoCaja;

    @BeforeEach
    void setUp() {
        CuentaContable ccBanco = CuentaContable.builder()
                .id(1L).codigo("1.1.02").nombre("Banco").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        CuentaContable ccCaja = CuentaContable.builder()
                .id(2L).codigo("1.1.01").nombre("Caja").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();

        fondoBanco = CuentaFondo.builder()
                .id(10L).nombre("Banco Nación").tipo(TipoCuentaFondo.BANCO).cuentaContable(ccBanco).activo(true).build();
        fondoCaja = CuentaFondo.builder()
                .id(11L).nombre("Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(ccCaja).activo(true).build();
    }

    @Test
    @DisplayName("crear: soporta las 3 modalidades válidas (cuenta corriente, efectivo caja y fondo directo)")
    void crear_tresModalidadesValidas() {
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.empty());
        when(medioPagoRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);
        when(medioPagoRepository.save(any(MedioPago.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cuentaFondoService.obtenerCuenta(10L)).thenReturn(fondoBanco);

        MedioPagoResponse fiado = service.crear(new CrearMedioPagoRequest(
                "Cuenta Corriente", null, null, true, false, BigDecimal.ZERO, BigDecimal.ZERO
        ));
        assertTrue(fiado.esCuentaCorriente());
        assertNull(fiado.formaPago());
        assertNull(fiado.cuentaFondoId());

        MedioPagoResponse efectivo = service.crear(new CrearMedioPagoRequest(
                "Efectivo", null, null, false, true, BigDecimal.ZERO, new BigDecimal("10.00")
        ));
        assertTrue(efectivo.usaFondoCaja());
        assertEquals(FormaPago.EFECTIVO, efectivo.formaPago());
        assertEquals(0, new BigDecimal("10.00").compareTo(efectivo.descuentoPorcentaje()));

        MedioPagoResponse debito = service.crear(new CrearMedioPagoRequest(
                "Débito Visa", FormaPago.DEBITO, 10L, false, false, new BigDecimal("5.00"), BigDecimal.ZERO
        ));
        assertEquals(10L, debito.cuentaFondoId());
        assertEquals(FormaPago.DEBITO, debito.formaPago());
        assertEquals(0, new BigDecimal("5.00").compareTo(debito.recargoPorcentaje()));
    }

    @Test
    @DisplayName("crear: rechaza nombre duplicado (409) y combinaciones inválidas de modalidad (422)")
    void crear_modalidadesInvalidasYDuplicado() {

        // Fondo directo apuntando al fondo de una caja física -> 422
        when(cajaService.buscarPorCuentaFondoId(11L)).thenReturn(Optional.of(Caja.builder().id(1L).nombre("Caja 1").build()));
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Efectivo Directo Mal", FormaPago.EFECTIVO, 11L, false, false, BigDecimal.ZERO, BigDecimal.ZERO)
        ));

        when(medioPagoRepository.existsByNombreIgnoreCase("Duplicado")).thenReturn(true);
        BusinessException exDup = assertThrows(BusinessException.class, () -> service.crear(
                new CrearMedioPagoRequest("Duplicado", null, null, true, false, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        assertEquals(HttpStatus.CONFLICT, exDup.getStatus());

        when(medioPagoRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);

        // Ambos flags activos
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Mixto", null, null, true, true, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        // Cuenta corriente con fondo o forma de pago
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Fiado Mal", FormaPago.EFECTIVO, null, true, false, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        // Fondo caja con cuentaFondoId o formaPago distinta de EFECTIVO
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Caja Mal 1", FormaPago.EFECTIVO, 10L, false, true, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Caja Mal 2", FormaPago.TRANSFERENCIA, null, false, true, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        // Fondo directo sin formaPago o sin cuentaFondoId
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Directo Mal", null, 10L, false, false, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
        assertUnprocessable(() -> service.crear(
                new CrearMedioPagoRequest("Directo Mal 2", FormaPago.QR, null, false, false, BigDecimal.ZERO, BigDecimal.ZERO)
        ));
    }

    @Test
    @DisplayName("RN-PRO-02 y límites de porcentajes: rechaza recargo+descuento, negativos y descuento > 100%")
    void porcentajes_reglasDeDominioYCasosLimite() {
        when(medioPagoRepository.existsByNombreIgnoreCase(anyString())).thenReturn(false);

        // Recargo y descuento simultáneos
        assertThrows(IllegalArgumentException.class, () -> service.crear(
                new CrearMedioPagoRequest("Ambos", null, null, false, true, new BigDecimal("5.00"), new BigDecimal("5.00"))
        ));
        // Descuento 100.01% supera tope
        assertThrows(IllegalArgumentException.class, () -> service.crear(
                new CrearMedioPagoRequest("Exceso", null, null, false, true, BigDecimal.ZERO, new BigDecimal("100.00"))
        ));
        // Porcentaje negativo
        assertThrows(IllegalArgumentException.class, () -> service.crear(
                new CrearMedioPagoRequest("Negativo", null, null, false, true, new BigDecimal("-0.01"), BigDecimal.ZERO)
        ));

        // Borde válido: descuento exacto de 100.00%
        when(medioPagoRepository.save(any(MedioPago.class))).thenAnswer(inv -> inv.getArgument(0));
        MedioPagoResponse borde = service.crear(
                new CrearMedioPagoRequest("Bonificado 99.99%", null, null, false, true, BigDecimal.ZERO, new BigDecimal("99.99"))
        );
        assertEquals(0, new BigDecimal("99.99").compareTo(borde.descuentoPorcentaje()));
    }

    @Test
    @DisplayName("MedioPago: calcula recargo/descuento HALF_UP y resuelve fondo según modalidad y sesión")
    void entidadMedioPago_calculosYResolucionDeFondo() {
        MedioPago tarjeta = MedioPago.crearFondoDirecto("Crédito", FormaPago.CREDITO, fondoBanco, new BigDecimal("7.50"), BigDecimal.ZERO);
        assertEquals(new BigDecimal("7.50"), tarjeta.calcularRecargo(new BigDecimal("100.00")));
        assertEquals(new BigDecimal("0.01"), tarjeta.calcularRecargo(new BigDecimal("0.10")));
        assertThrows(IllegalArgumentException.class, () -> tarjeta.calcularRecargo(BigDecimal.ZERO));

        assertEquals(Optional.of(fondoBanco), tarjeta.resolverCuentaFondo(null));

        MedioPago fiado = MedioPago.crearCuentaCorriente("Fiado", BigDecimal.ZERO, BigDecimal.ZERO);
        assertTrue(fiado.resolverCuentaFondo(null).isEmpty());

        MedioPago efectivo = MedioPago.crearEfectivoCaja("Efectivo", BigDecimal.ZERO, BigDecimal.ZERO);
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();
        SesionCaja abierta = SesionCaja.builder().id(1L).caja(caja).estado(EstadoCaja.ABIERTA).build();
        SesionCaja cerrada = SesionCaja.builder().id(2L).caja(caja).estado(EstadoCaja.CERRADA).build();

        assertEquals(Optional.of(fondoCaja), efectivo.resolverCuentaFondo(abierta));
        assertThrows(IllegalStateException.class, () -> efectivo.resolverCuentaFondo(null));
        assertThrows(IllegalStateException.class, () -> efectivo.resolverCuentaFondo(cerrada));
    }

    @Test
    @DisplayName("editar, activar y obtenerOperable: validan 404, duplicados y estado activo")
    void editarActivarYObtenerOperable_casosDeError() {
        when(medioPagoRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.buscar(99L));

        MedioPago mp = MedioPago.crearFondoDirecto("Débito", FormaPago.DEBITO, fondoBanco, BigDecimal.ZERO, BigDecimal.ZERO);
        when(medioPagoRepository.findById(1L)).thenReturn(Optional.of(mp));
        when(medioPagoRepository.existsByNombreIgnoreCaseAndIdNot("Otro", 1L)).thenReturn(true);

        BusinessException exDup = assertThrows(BusinessException.class, () ->
                service.editar(1L, new ActualizarMedioPagoRequest("Otro", BigDecimal.ZERO, BigDecimal.ZERO))
        );
        assertEquals(HttpStatus.CONFLICT, exDup.getStatus());

        mp.desactivar();
        assertThrows(IllegalStateException.class, () -> service.obtenerOperable(1L));

        // No permite reactivar si su cuenta de fondo está inactiva
        fondoBanco.setActivo(false);
        assertThrows(IllegalStateException.class, () -> service.activar(1L));
    }

    @Test
    @DisplayName("listar, editar y activar/desactivar: cubren caminos felices de gestión")
    void listarEditarYEstados_caminosFelices() {
        MedioPago mp = MedioPago.crearFondoDirecto("Débito", FormaPago.DEBITO, fondoBanco, BigDecimal.ZERO, BigDecimal.ZERO);
        when(medioPagoRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(mp));
        when(medioPagoRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(mp));
        when(medioPagoRepository.findById(1L)).thenReturn(Optional.of(mp));
        when(medioPagoRepository.existsByNombreIgnoreCaseAndIdNot("Débito Nuevo", 1L)).thenReturn(false);

        assertEquals(1, service.listar(true).size());
        assertEquals(1, service.listar(false).size());

        MedioPagoResponse editado = service.editar(1L, new ActualizarMedioPagoRequest("Débito Nuevo", new BigDecimal("3.00"), BigDecimal.ZERO));
        assertEquals("Débito Nuevo", editado.nombre());
        assertEquals(new BigDecimal("3.00"), editado.recargoPorcentaje());

        service.desactivar(1L);
        assertFalse(mp.isActivo());
        service.activar(1L);
        assertTrue(mp.isActivo());
    }

    private void assertUnprocessable(Runnable accion) {
        BusinessException ex = assertThrows(BusinessException.class, accion::run);
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
    }
}