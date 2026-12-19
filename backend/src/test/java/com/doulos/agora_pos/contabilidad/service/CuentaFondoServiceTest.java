package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoCrearDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponseDTO;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaFondoServiceTest {

    @Mock private CuentaFondoRepository cuentaFondoRepository;
    @Mock private CuentaContableService cuentaContableService;

    @InjectMocks
    private CuentaFondoService service;

    private CuentaContable cuentaActivo;

    @BeforeEach
    void setUp() {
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
        CuentaFondoCrearDTO dto = new CuentaFondoCrearDTO(10L, "  Caja Principal  ", TipoCuentaFondo.EFECTIVO);
        when(cuentaFondoRepository.existsByNombre(dto.nombre())).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableId(10L)).thenReturn(false);
        when(cuentaContableService.obtenerEntidadActivaEImputable(10L)).thenReturn(cuentaActivo);
        when(cuentaFondoRepository.save(any(CuentaFondo.class))).thenAnswer(inv -> {
            CuentaFondo f = inv.getArgument(0);
            f.setId(1L);
            return f;
        });

        CuentaFondoResponseDTO res = service.crearCuenta(dto);

        assertEquals(1L, res.id());
        assertEquals("Caja Principal", res.nombre());
        assertEquals(0, BigDecimal.ZERO.compareTo(res.saldoActual()));
        assertTrue(res.activo());
    }

    @Test
    @DisplayName("RN-CON-08: rechaza nombre duplicado o cuenta contable ya asignada con 409")
    void crearCuenta_duplicados_lanzaConflict() {
        CuentaFondoCrearDTO dto = new CuentaFondoCrearDTO(10L, "Caja 1", TipoCuentaFondo.EFECTIVO);

        when(cuentaFondoRepository.existsByNombre("Caja 1")).thenReturn(true);
        BusinessException exNombre = assertThrows(BusinessException.class, () -> service.crearCuenta(dto));
        assertEquals(HttpStatus.CONFLICT, exNombre.getStatus());

        when(cuentaFondoRepository.existsByNombre("Caja 1")).thenReturn(false);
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
        CuentaFondoCrearDTO dto = new CuentaFondoCrearDTO(20L, "Fondo Inválido", TipoCuentaFondo.BANCO);

        when(cuentaFondoRepository.existsByNombre("Fondo Inválido")).thenReturn(false);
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
    @DisplayName("impactarSiEsFondo: valida borde 0.00 vs -0.01 en EFECTIVO e ignora cuentas sin fondo")
    void impactarSiEsFondo_limitesYNoFondo() {
        CuentaFondo efectivo = crearFondo(1L, TipoCuentaFondo.EFECTIVO, "50.00", true);
        when(cuentaFondoRepository.findByCuentaContableId(10L)).thenReturn(Optional.of(efectivo));
        when(cuentaFondoRepository.findByCuentaContableId(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () ->
                service.impactarSiEsFondo(10L, BigDecimal.ZERO, new BigDecimal("50.01"))
        );

        service.impactarSiEsFondo(10L, BigDecimal.ZERO, new BigDecimal("50.00"));
        assertEquals(0, BigDecimal.ZERO.compareTo(efectivo.getSaldoActual()));

        assertDoesNotThrow(() -> service.impactarSiEsFondo(99L, new BigDecimal("100.00"), BigDecimal.ZERO));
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