package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.repository.LineaAsientoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaContableServiceTest {

    @Mock private CuentaContableRepository cuentaContableRepository;
    @Mock private LineaAsientoRepository lineaAsientoRepository;
    @Mock private CuentaAutomaticaRepository cuentaAutomaticaRepository;
    @Mock private CuentaFondoRepository cuentaFondoRepository;

    @InjectMocks
    private CuentaContableService service;

    @Test
    @DisplayName("crearCuentaContable: crea subcuenta imputable bajo padre agrupador del mismo tipo")
    void crear_subcuentaValida_guardaYDevuelveDto() {
        CuentaContable padre = crearCuenta(1L, null, "1.1", "Activo Corriente", TipoCuentaContable.ACTIVO, false, true);
        CuentaContableRequest dto = new CuentaContableRequest(1L, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, true);

        when(cuentaContableRepository.existsByCodigo("1.1.01")).thenReturn(false);
        when(cuentaContableRepository.existsByNombre("Caja")).thenReturn(false);
        when(cuentaContableRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(padre));
        when(cuentaContableRepository.save(any(CuentaContable.class))).thenAnswer(inv -> {
            CuentaContable c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CuentaContableResponse res = service.crearCuentaContable(dto);

        assertEquals(10L, res.id());
        assertEquals(1L, res.padreId());
        assertEquals("1.1.01", res.codigo());
        assertTrue(res.imputable());
    }

    @Test
    @DisplayName("crearCuentaContable: rechaza padre imputable o con distinto tipo")
    void crear_padreInvalido_lanzaExcepcion() {
        CuentaContable padreImputable = crearCuenta(2L, null, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, true, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(2L)).thenReturn(Optional.of(padreImputable));

        assertThrows(IllegalStateException.class, () -> service.crearCuentaContable(
                new CuentaContableRequest(2L, "1.1.01.01", "Subcaja", TipoCuentaContable.ACTIVO, true)
        ));

        CuentaContable padrePasivo = crearCuenta(3L, null, "2", "Pasivo", TipoCuentaContable.PASIVO, false, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(3L)).thenReturn(Optional.of(padrePasivo));

        assertThrows(IllegalArgumentException.class, () -> service.crearCuentaContable(
                new CuentaContableRequest(3L, "1.9", "Descalzada", TipoCuentaContable.ACTIVO, true)
        ));
    }

    @Test
    @DisplayName("editarCuenta: impide ser padre de sí misma y detecta ciclos indirectos")
    void editar_cicloJerarquico_lanzaIllegalArgument() {
        CuentaContable cuentaA = crearCuenta(1L, null, "1", "Activo", TipoCuentaContable.ACTIVO, false, true);
        CuentaContable cuentaB = crearCuenta(2L, cuentaA, "1.1", "Corriente", TipoCuentaContable.ACTIVO, false, true);

        when(cuentaContableRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(cuentaA));

        assertThrows(IllegalArgumentException.class, () -> service.editarCuenta(
                1L, new CuentaContableRequest(1L, "1", "Activo", TipoCuentaContable.ACTIVO, false)
        ));

        when(cuentaContableRepository.findByIdAndActivoTrue(2L)).thenReturn(Optional.of(cuentaB));

        assertThrows(IllegalArgumentException.class, () -> service.editarCuenta(
                1L, new CuentaContableRequest(2L, "1", "Activo", TipoCuentaContable.ACTIVO, false)
        ));
    }

    @Test
    @DisplayName("editarCuenta: bloquea cambiar tipo o desmarcar imputable si ya tiene movimientos")
    void editar_conMovimientos_bloqueaCambiosEstructurales() {
        CuentaContable cuenta = crearCuenta(5L, null, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, true, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(5L)).thenReturn(Optional.of(cuenta));
        when(lineaAsientoRepository.existsByCuentaContableId(5L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                5L, new CuentaContableRequest(null, "1.1.01", "Caja", TipoCuentaContable.EGRESO, true)
        ));

        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                5L, new CuentaContableRequest(null, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, false)
        ));
    }

    @Test
    @DisplayName("desactivarCuenta: bloquea si tiene subcuentas, cuenta automática o fondo activo")
    void desactivar_conDependenciasActivas_lanzaIllegalState() {
        CuentaContable cuenta = crearCuenta(8L, null, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, true, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(8L)).thenReturn(Optional.of(cuenta));

        when(cuentaContableRepository.existsByPadreIdAndActivoTrue(8L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.desactivarCuenta(8L));

        when(cuentaContableRepository.existsByPadreIdAndActivoTrue(8L)).thenReturn(false);
        when(cuentaAutomaticaRepository.existsByCuentaContableId(8L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.desactivarCuenta(8L));

        when(cuentaAutomaticaRepository.existsByCuentaContableId(8L)).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableIdAndActivoTrue(8L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.desactivarCuenta(8L));

        assertTrue(cuenta.isActivo());
    }

    @Test
    @DisplayName("activarCuenta: bloquea reactivar si su padre está inactivo")
    void activar_conPadreInactivo_lanzaIllegalState() {
        CuentaContable padreInactivo = crearCuenta(1L, null, "1", "Activo", TipoCuentaContable.ACTIVO, false, false);
        CuentaContable hijaInactiva = crearCuenta(2L, padreInactivo, "1.1", "Caja", TipoCuentaContable.ACTIVO, true, false);
        when(cuentaContableRepository.findById(2L)).thenReturn(Optional.of(hijaInactiva));

        assertThrows(IllegalStateException.class, () -> service.activarCuenta(2L));
        assertFalse(hijaInactiva.isActivo());
    }

    @Test
    @DisplayName("editarCuenta: rechaza cambiar tipo o desmarcar imputable si está vinculada a CuentaFondo o CuentaAutomatica")
    void editar_conReferencias_bloqueaCambiosCriticos() {
        CuentaContable cuenta = crearCuenta(5L, null, "1.1.01", "Caja 1", TipoCuentaContable.ACTIVO, true, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(5L)).thenReturn(Optional.of(cuenta));
        when(cuentaContableRepository.existsByCodigoAndIdNot("1.1.01", 5L)).thenReturn(false);
        when(cuentaContableRepository.existsByNombreAndIdNot("Caja 1", 5L)).thenReturn(false);
        when(cuentaContableRepository.existsByPadreId(5L)).thenReturn(false);
        when(lineaAsientoRepository.existsByCuentaContableId(5L)).thenReturn(false);

        // RN-CON-08: vinculada a CuentaFondo no puede cambiar tipo a EGRESO
        when(cuentaFondoRepository.existsByCuentaContableId(5L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                5L, new CuentaContableRequest(null, "1.1.01", "Caja 1", TipoCuentaContable.EGRESO, true)
        ));

        // Vinculada a CuentaFondo tampoco puede pasar a no imputable
        when(cuentaAutomaticaRepository.existsByCuentaContableId(5L)).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                5L, new CuentaContableRequest(null, "1.1.01", "Caja 1", TipoCuentaContable.ACTIVO, false)
        ));

        // Asignada en CuentaAutomatica no puede pasar a no imputable
        when(cuentaAutomaticaRepository.existsByCuentaContableId(5L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                5L, new CuentaContableRequest(null, "1.1.01", "Caja 1", TipoCuentaContable.ACTIVO, false)
        ));
    }

    @Test
    @DisplayName("editarCuenta: bloquea cambios estructurales si tiene subcuentas y permite edición válida")
    void editar_conSubcuentasYCaminoFeliz() {
        CuentaContable agrupadora = crearCuenta(1L, null, "1", "Activo", TipoCuentaContable.ACTIVO, false, true);
        when(cuentaContableRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(agrupadora));
        when(cuentaContableRepository.existsByCodigoAndIdNot("1", 1L)).thenReturn(false);
        when(cuentaContableRepository.existsByNombreAndIdNot("Activo Total", 1L)).thenReturn(false);

        when(cuentaContableRepository.existsByPadreId(1L)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                1L, new CuentaContableRequest(null, "1", "Activo Total", TipoCuentaContable.PASIVO, false)
        ));
        assertThrows(IllegalStateException.class, () -> service.editarCuenta(
                1L, new CuentaContableRequest(null, "1", "Activo Total", TipoCuentaContable.ACTIVO, true)
        ));

        // Renombrar manteniendo tipo e imputable = false funciona
        CuentaContableResponse res = service.editarCuenta(
                1L, new CuentaContableRequest(null, "1", "Activo Total", TipoCuentaContable.ACTIVO, false)
        );
        assertEquals("1", res.codigo());
        assertEquals("Activo Total", res.nombre());
    }

    @Test
    @DisplayName("desactivarCuenta, activarCuenta y obtenerEntidadActivaEImputable: caminos completos")
    void estadoYOperabilidad_caminosCompletos() {
        CuentaContable padre = crearCuenta(1L, null, "1", "Activo", TipoCuentaContable.ACTIVO, false, true);
        CuentaContable hija = crearCuenta(2L, padre, "1.1", "Caja", TipoCuentaContable.ACTIVO, true, true);

        when(cuentaContableRepository.findByIdAndActivoTrue(2L)).thenReturn(Optional.of(hija));
        when(cuentaContableRepository.existsByPadreIdAndActivoTrue(2L)).thenReturn(false);
        when(cuentaAutomaticaRepository.existsByCuentaContableId(2L)).thenReturn(false);
        when(cuentaFondoRepository.existsByCuentaContableIdAndActivoTrue(2L)).thenReturn(false);

        service.desactivarCuenta(2L);
        assertFalse(hija.isActivo());

        // Cuenta inactiva falla en obtenerEntidadActivaEImputable
        when(cuentaContableRepository.findById(2L)).thenReturn(Optional.of(hija));
        assertThrows(IllegalStateException.class, () -> service.obtenerEntidadActivaEImputable(2L));

        // Reactiva con padre activo y vuelve a ser operable (idempotente si ya está activa)
        CuentaContableResponse activada = service.activarCuenta(2L);
        assertTrue(activada.activo());
        assertTrue(service.activarCuenta(2L).activo());
        assertSame(hija, service.obtenerEntidadActivaEImputable(2L));
    }

    private CuentaContable crearCuenta(
            Long id, CuentaContable padre, String codigo, String nombre,
            TipoCuentaContable tipo, boolean imputable, boolean activo
    ) {
        return CuentaContable.builder()
                .id(id)
                .padre(padre)
                .codigo(codigo)
                .nombre(nombre)
                .tipo(tipo)
                .imputable(imputable)
                .activo(activo)
                .build();
    }
}