package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.domain.ValidadorBajaCuentaFondo;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoActualizarRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.repository.LineaAsientoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaFondoServiceTest {

    @Mock private CuentaFondoRepository cuentaFondoRepository;
    @Mock private CuentaContableService cuentaContableService;
    @Mock private LineaAsientoRepository lineaAsientoRepository;
    @Mock private ValidadorBajaCuentaFondo validadorBaja;

    private CuentaFondoService service;
    private CuentaContable cuentaActivo;

    @BeforeEach
    void setUp() {
        // Instancia explícitamente para pasar List<ValidadorBajaCuentaFondo> al constructor
        service = new CuentaFondoService(
                cuentaFondoRepository, cuentaContableService, lineaAsientoRepository, List.of(validadorBaja)
        );
        cuentaActivo = CuentaContable.builder()
                .id(10L)
                .codigo("1.1.01.01")
                .nombre("Caja 1")
                .tipo(TipoCuentaContable.ACTIVO)
                .imputable(true)
                .activo(true)
                .build();
    }

    @Test
    @DisplayName("crearCuenta: cuenta ACTIVO libre crea fondo con nombre recortado y saldo 0")
    void crearCuenta_valida_guardaConSaldoCero() {
        CrearCuentaFondoRequest dto = new CrearCuentaFondoRequest(10L, "Caja Principal", TipoCuentaFondo.EFECTIVO);
        when(cuentaFondoRepository.existsByNombreIgnoreCase(dto.nombre())).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableId(10L)).thenReturn(false);
        when(cuentaContableService.obtenerEntidadActivaEImputable(10L)).thenReturn(cuentaActivo);
        when(cuentaFondoRepository.save(any(CuentaFondo.class))).thenAnswer(inv -> {
            CuentaFondo f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        CuentaFondoResponse res = service.crearCuenta(dto);

        assertEquals(1L, res.id());
        assertEquals("Caja Principal", res.nombre());
        assertEquals(0, BigDecimal.ZERO.compareTo(res.saldoActual()));
        assertTrue(res.activo());
    }

    @Test
    @DisplayName("RN-CON-08: rechaza nombre duplicado o cuenta contable ya asignada con 409")
    void crearCuenta_duplicados_lanzaConflict() {
        CrearCuentaFondoRequest dto = new CrearCuentaFondoRequest(10L, "Caja 1", TipoCuentaFondo.EFECTIVO);

        when(cuentaFondoRepository.existsByNombreIgnoreCase("Caja 1")).thenReturn(true);
        BusinessException exNombre = assertThrows(BusinessException.class, () -> service.crearCuenta(dto));
        assertEquals(HttpStatus.CONFLICT, exNombre.getStatus());

        when(cuentaFondoRepository.existsByNombreIgnoreCase("Caja 1")).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableId(10L)).thenReturn(true);
        BusinessException exCuenta = assertThrows(BusinessException.class, () -> service.crearCuenta(dto));
        assertEquals(HttpStatus.CONFLICT, exCuenta.getStatus());

        verify(cuentaFondoRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = TipoCuentaContable.class, names = {"PASIVO", "PATRIMONIO_NETO", "INGRESO", "EGRESO"})
    @DisplayName("RN-CON-08: rechaza vincular fondo a cualquier tipo contable distinto de ACTIVO")
    void crearCuenta_tipoDistintoDeActivo_lanzaIllegalArgument(TipoCuentaContable tipoInvalido) {
        CuentaContable cuentaInvalida = CuentaContable.builder()
                .id(20L).codigo("2.1").nombre("Otra").tipo(tipoInvalido).imputable(true).activo(true).build();
        CrearCuentaFondoRequest dto = new CrearCuentaFondoRequest(20L, "Fondo Inválido", TipoCuentaFondo.BANCO);

        when(cuentaFondoRepository.existsByNombreIgnoreCase("Fondo Inválido")).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableId(20L)).thenReturn(false);
        when(cuentaContableService.obtenerEntidadActivaEImputable(20L)).thenReturn(cuentaInvalida);

        assertThrows(IllegalArgumentException.class, () -> service.crearCuenta(dto));
        verify(cuentaFondoRepository, never()).save(any());
    }

    @Test
    @DisplayName("obtenerFondoEfectivoActivo: acepta EFECTIVO activo y rechaza BANCO o BILLETERA_VIRTUAL con 422")
    void obtenerFondoEfectivoActivo_particionesPorTipo() {
        CuentaFondo efectivo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "500.00", true);
        CuentaFondo banco = crearFondo(2L, TipoCuentaFondo.BANCO, "500.00", true);
        CuentaFondo billetera = crearFondo(3L, TipoCuentaFondo.BILLETERA_VIRTUAL, "500.00", true);

        when(cuentaFondoRepository.findById(1L)).thenReturn(Optional.of(efectivo));
        when(cuentaFondoRepository.findById(2L)).thenReturn(Optional.of(banco));
        when(cuentaFondoRepository.findById(3L)).thenReturn(Optional.of(billetera));

        assertSame(efectivo, service.obtenerFondoEfectivoActivo(1L));

        BusinessException exBanco = assertThrows(BusinessException.class, () -> service.obtenerFondoEfectivoActivo(2L));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exBanco.getStatus());

        BusinessException exBilletera = assertThrows(BusinessException.class, () -> service.obtenerFondoEfectivoActivo(3L));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exBilletera.getStatus());
    }

    @Test
    @DisplayName("obtenerYBloquearActivo: lanza 404 si no existe y 409 si el fondo o su cuenta están inactivos")
    void obtenerYBloquearActivo_casosDeError() {
        when(cuentaFondoRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.obtenerYBloquearActivo(99L));

        CuentaFondo inactivo = crearFondo(4L, TipoCuentaFondo.EFECTIVO, "100.00", false);
        when(cuentaFondoRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(inactivo));
        assertThrows(IllegalStateException.class, () -> service.obtenerYBloquearActivo(4L));

        cuentaActivo.setActivo(false);
        CuentaFondo cuentaInactiva = crearFondo(5L, TipoCuentaFondo.EFECTIVO, "100.00", true);
        when(cuentaFondoRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(cuentaInactiva));
        assertThrows(IllegalStateException.class, () -> service.obtenerYBloquearActivo(5L));
    }

    @Test
    @DisplayName("RN-CAJ-09: debitar EFECTIVO permite llegar exactamente a 0.00 y rechaza 0.01 de exceso")
    void debitar_efectivo_casosLimite() {
        CuentaFondo efectivo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "100.00", true);

        assertThrows(IllegalStateException.class, () -> service.debitar(efectivo, new BigDecimal("100.01")));
        assertEquals(0, new BigDecimal("100.00").compareTo(efectivo.getSaldoActual()));

        service.debitar(efectivo, new BigDecimal("100.00"));
        assertEquals(0, BigDecimal.ZERO.compareTo(efectivo.getSaldoActual()));
    }

    @ParameterizedTest
    @EnumSource(value = TipoCuentaFondo.class, names = {"BANCO", "BILLETERA_VIRTUAL"})
    @DisplayName("debitar: BANCO y BILLETERA_VIRTUAL admiten descubierto (saldo negativo)")
    void debitar_bancoYBilletera_permitenNegativo(TipoCuentaFondo tipo) {
        CuentaFondo fondo = crearFondo(2L, tipo, "100.00", true);

        service.debitar(fondo, new BigDecimal("150.00"));

        assertEquals(0, new BigDecimal("-50.00").compareTo(fondo.getSaldoActual()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-0.01", "-100.00"})
    @DisplayName("debitar y acreditar: rechazan montos <= 0 y null")
    void debitarYAcreditar_montosInvalidos_lanzanIllegalArgument(String montoInvalido) {
        CuentaFondo fondo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "500.00", true);
        BigDecimal monto = new BigDecimal(montoInvalido);

        assertThrows(IllegalArgumentException.class, () -> service.debitar(fondo, monto));
        assertThrows(IllegalArgumentException.class, () -> service.acreditar(fondo, monto));
        assertThrows(IllegalArgumentException.class, () -> service.debitar(fondo, null));
        assertThrows(IllegalArgumentException.class, () -> service.acreditar(fondo, null));
    }

    @Test
    @DisplayName("acreditar: suma monto mínimo válido de 0.01")
    void acreditar_montoMinimo_incrementaSaldo() {
        CuentaFondo fondo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "10.00", true);

        service.acreditar(fondo, new BigDecimal("0.01"));

        assertEquals(0, new BigDecimal("10.01").compareTo(fondo.getSaldoActual()));
    }

    @Test
    @DisplayName("RN-CON-10: rechaza crear fondo sobre cuenta contable que ya tiene movimientos (409)")
    void crearCuenta_cuentaConMovimientosPrevios_lanzaConflict() {
        CrearCuentaFondoRequest dto = new CrearCuentaFondoRequest(10L, "Caja Tarde", TipoCuentaFondo.EFECTIVO);
        when(cuentaFondoRepository.existsByNombreIgnoreCase("Caja Tarde")).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableId(10L)).thenReturn(false);
        when(lineaAsientoRepository.existsByCuentaContableId(10L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.crearCuenta(dto));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(cuentaFondoRepository, never()).save(any());
    }

    @Test
    @DisplayName("impactarSiSonFondos: bloquea en orden ascendente de ID, aplica neto y valida efectivo >= 0")
    void impactarSiSonFondos_limitesYOrdenDeLocks() {
        CuentaFondo fondo1 = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "50.00", true);
        CuentaFondo fondo2 = crearFondo(2L, TipoCuentaFondo.BANCO, "100.00", true);

        Map<Long, BigDecimal> netos = Map.of(
                10L, new BigDecimal("-50.00"),
                20L, new BigDecimal("25.00"),
                99L, new BigDecimal("25.00")
        );
        when(cuentaFondoRepository.findIdsPorCuentaContableIdsOrdenados(netos.keySet())).thenReturn(List.of(
                CuentaFondoRepository.FondoContableProjection.of(1L, 10L),
                CuentaFondoRepository.FondoContableProjection.of(2L, 20L)
        ));
        when(cuentaFondoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(fondo1));
        when(cuentaFondoRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(fondo2));

        service.impactarSiSonFondos(netos);

        InOrder orden = inOrder(cuentaFondoRepository);
        orden.verify(cuentaFondoRepository).findByIdForUpdate(1L);
        orden.verify(cuentaFondoRepository).findByIdForUpdate(2L);
        assertEquals(0, BigDecimal.ZERO.compareTo(fondo1.getSaldoActual()));
        assertEquals(0, new BigDecimal("125.00").compareTo(fondo2.getSaldoActual()));

        // Exceso de 0.01 en efectivo -> IllegalStateException
        Map<Long, BigDecimal> exceso = Map.of(10L, new BigDecimal("-0.01"));
        when(cuentaFondoRepository.findIdsPorCuentaContableIdsOrdenados(exceso.keySet()))
                .thenReturn(List.of(CuentaFondoRepository.FondoContableProjection.of(1L, 10L)));
        assertThrows(IllegalStateException.class, () -> service.impactarSiSonFondos(exceso));
    }

    @Test
    @DisplayName("obtenerListaCuentaFondo y editarCuenta: filtran por soloActivos, validan nombre duplicado y actualizan")
    void listarYEditarCuenta() {
        CuentaFondo fondo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "0.00", true);
        when(cuentaFondoRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(fondo));
        when(cuentaFondoRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(fondo));

        assertEquals(1, service.obtenerListaCuentaFondo(true).size());
        assertEquals(1, service.obtenerListaCuentaFondo(false).size());

        when(cuentaFondoRepository.findById(1L)).thenReturn(Optional.of(fondo));
        when(cuentaFondoRepository.existsByNombreIgnoreCaseAndIdNot("Duplicado", 1L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.editarCuenta(1L, new CuentaFondoActualizarRequest("Duplicado"))).getStatus());

        when(cuentaFondoRepository.existsByNombreIgnoreCaseAndIdNot("Caja Principal", 1L)).thenReturn(false);
        CuentaFondoResponse editada = service.editarCuenta(1L, new CuentaFondoActualizarRequest("  Caja Principal  "));
        assertEquals("Caja Principal", editada.nombre());
    }

    @Test
    @DisplayName("desactivarCuenta y activarCuenta: exigen saldo 0, sin dependencias activas y cuenta contable operable")
    void desactivarYActivarCuenta() {
        CuentaFondo conSaldo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "10.00", true);
        when(cuentaFondoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(conSaldo));
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.desactivarCuenta(1L)).getStatus());
        assertTrue(conSaldo.isActivo());

        CuentaFondo enCero = crearFondo(2L, TipoCuentaFondo.BANCO, "0.00", true);
        when(cuentaFondoRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(enCero));
        doThrow(BusinessException.conflict("Medio activo")).when(validadorBaja).validarDesactivacion(2L);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.desactivarCuenta(2L)).getStatus());

        doNothing().when(validadorBaja).validarDesactivacion(2L);
        service.desactivarCuenta(2L);
        assertFalse(enCero.isActivo());

        // No reactiva si la cuenta contable está inactiva
        cuentaActivo.setActivo(false);
        when(cuentaFondoRepository.findById(2L)).thenReturn(Optional.of(enCero));
        assertThrows(IllegalStateException.class, () -> service.activarCuenta(2L));

        cuentaActivo.setActivo(true);
        service.activarCuenta(2L);
        assertTrue(enCero.isActivo());
    }

    private CuentaFondo crearFondo(Long id, TipoCuentaFondo tipo, String saldo, boolean activo) {
        return CuentaFondo.builder()
                .id(id)
                .nombre("Fondo " + id)
                .tipo(tipo)
                .cuentaContable(cuentaActivo)
                .saldoActual(new BigDecimal(saldo))
                .activo(activo)
                .build();
    }
}