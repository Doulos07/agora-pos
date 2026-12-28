package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.SesionCajaRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CajaServiceTest {

    @Mock private CajaRepository cajaRepository;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private SesionCajaRepository sesionCajaRepository;

    @InjectMocks
    private CajaService service;

    private CuentaFondo fondo1;
    private CuentaFondo fondo2;
    private Caja caja;

    @BeforeEach
    void setUp() {
        CuentaContable cc1 = CuentaContable.builder()
                .id(100L).codigo("1.1.01.01").nombre("Caja 1").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        CuentaContable cc2 = CuentaContable.builder()
                .id(101L).codigo("1.1.01.02").nombre("Caja 2").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        fondo1 = CuentaFondo.builder().id(10L).nombre("Fondo Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(cc1).activo(true).build();
        fondo2 = CuentaFondo.builder().id(20L).nombre("Fondo Caja 2").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(cc2).activo(true).build();
        caja = Caja.builder().id(1L).nombre("Caja 1").ubicacion("Entrada").cuentaFondo(fondo1).activo(true).build();

    }

    @Test
    @DisplayName("crearCaja: valida unicidad y vincula fondo EFECTIVO activo")
    void crearCaja_valida_guardaYRecortaEspacios() {
        CrearCajaRequest dto = new CrearCajaRequest("  Caja 1  ", "  Salón  ", 10L);
        when(cajaRepository.existsByNombreIgnoreCase(dto.nombre().trim())).thenReturn(false);
        when(cajaRepository.existsByCuentaFondoId(10L)).thenReturn(false);
        when(cuentaFondoService.obtenerFondoEfectivoActivo(10L)).thenReturn(fondo1);
        when(cajaRepository.save(any(Caja.class))).thenAnswer(inv -> {
            Caja c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CajaDetailResponse res = service.crearCaja(dto);

        assertEquals(1L, res.id());
        assertEquals("Caja 1", res.nombre());
        assertEquals("Salón", res.ubicacion());
        assertTrue(res.activo());
        assertEquals(10L, res.cuentaFondoId());
        assertEquals(0, BigDecimal.ZERO.compareTo(res.saldoActual()));
    }

    @Test
    @DisplayName("crearCaja: rechaza nombre duplicado o fondo ya asignado a otra caja")
    void crearCaja_duplicados_lanzanIllegalState() {
        CrearCajaRequest dto = new CrearCajaRequest("Caja 1", null, 10L);

        when(cajaRepository.existsByNombreIgnoreCase("Caja 1")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.crearCaja(dto));

        when(cajaRepository.existsByNombreIgnoreCase("Caja 1")).thenReturn(false);
        when(cajaRepository.existsByCuentaFondoId(10L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.crearCaja(dto));

        verify(cajaRepository, never()).save(any());
    }

    @Test
    @DisplayName("editarCaja: permite cambiar fondo sin sesiones previas y bloquea si ya tuvo sesiones")
    void editarCaja_cambioDeFondo_dependeDeHistorialDeSesiones() {
        CrearCajaRequest dto = new CrearCajaRequest("Caja 1 Renombrada", "Fondo", 20L);
        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));
        when(cajaRepository.existsByNombreIgnoreCaseAndIdNot(dto.nombre(), 1L)).thenReturn(false);
        when(cajaRepository.existsByCuentaFondoIdAndIdNot(20L, 1L)).thenReturn(false);

        when(sesionCajaRepository.existsByCajaId(1L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.editarCaja(1L, dto));

        when(sesionCajaRepository.existsByCajaId(1L)).thenReturn(false);
        when(cuentaFondoService.obtenerFondoEfectivoActivo(20L)).thenReturn(fondo2);
        when(cajaRepository.saveAndFlush(caja)).thenReturn(caja);

        CajaDetailResponse res = service.editarCaja(1L, dto);

        assertEquals("Caja 1 Renombrada", res.nombre());
        assertSame(fondo2, caja.getCuentaFondo());
    }

    @Test
    @DisplayName("editarCaja: permite editar nombre manteniendo el mismo fondo aunque tenga sesiones")
    void editarCaja_mismoFondoConSesiones_actualizaSinBloquear() {
        CrearCajaRequest dto = new CrearCajaRequest("Caja Principal", "Mostrador", 10L);
        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));
        when(cajaRepository.existsByNombreIgnoreCaseAndIdNot(dto.nombre(), 1L)).thenReturn(false);
        when(cajaRepository.existsByCuentaFondoIdAndIdNot(10L, 1L)).thenReturn(false);
        when(cajaRepository.saveAndFlush(caja)).thenReturn(caja);

        CajaDetailResponse res = service.editarCaja(1L, dto);

        assertEquals("Caja Principal", res.nombre());
        verify(sesionCajaRepository, never()).existsByCajaId(any());
    }

    @Test
    @DisplayName("desactivarCaja: bloquea con sesión ABIERTA y desactiva si está libre")
    void desactivarCaja_particionesDeEstado() {
        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));

        when(sesionCajaRepository.existsByCajaIdAndEstado(1L, EstadoCaja.ABIERTA)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.desactivarCaja(1L));
        assertTrue(caja.isActivo());

        when(sesionCajaRepository.existsByCajaIdAndEstado(1L, EstadoCaja.ABIERTA)).thenReturn(false);
        service.desactivarCaja(1L);
        assertFalse(caja.isActivo());
    }

    @Test
    @DisplayName("activarCaja: bloquea si la cuenta de fondo está inactiva")
    void activarCaja_dependeDeFondoActivo() {
        caja.setActivo(false);
        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));

        fondo1.setActivo(false);
        assertThrows(IllegalStateException.class, () -> service.activarCaja(1L));
        assertFalse(caja.isActivo());

        fondo1.setActivo(true);
        service.activarCaja(1L);
        assertTrue(caja.isActivo());
    }

    @Test
    @DisplayName("obtenerCajaActiva: valida existencia, caja activa y fondo activo")
    void obtenerCajaActiva_particiones() {
        when(cajaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.obtenerCajaActiva(99L));

        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));
        assertSame(caja, service.obtenerCajaActiva(1L));

        caja.setActivo(false);
        assertThrows(IllegalStateException.class, () -> service.obtenerCajaActiva(1L));

        caja.setActivo(true);
        fondo1.setActivo(false);
        assertThrows(IllegalStateException.class, () -> service.obtenerCajaActiva(1L));
    }

    @Test
    @DisplayName("listarCajas y editarCaja: mapea CajaListResponse y normaliza ubicación en blanco a null")
    void listarYEditarConUbicacionBlanca() {
        when(cajaRepository.findAll()).thenReturn(List.of(caja));
        var lista = service.listarCajas();
        assertEquals(1, lista.size());
        assertEquals(10L, lista.get(0).cuentaFondoId());
        assertEquals(0, BigDecimal.ZERO.compareTo(lista.get(0).saldoActual()));

        CrearCajaRequest dto = new CrearCajaRequest("  Caja 1  ", "   ", 10L);
        when(cajaRepository.findById(1L)).thenReturn(Optional.of(caja));
        when(cajaRepository.existsByNombreIgnoreCaseAndIdNot("Caja 1", 1L)).thenReturn(false);
        when(cajaRepository.existsByCuentaFondoIdAndIdNot(10L, 1L)).thenReturn(false);
        when(cajaRepository.saveAndFlush(caja)).thenReturn(caja);

        CajaDetailResponse res = service.editarCaja(1L, dto);
        assertEquals("Caja 1", res.nombre());
        assertNull(res.ubicacion());
    }
}