package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaAutomaticaServiceTest {

    @Mock private CuentaAutomaticaRepository cuentaAutomaticaRepository;
    @Mock private CuentaContableRepository cuentaContableRepository;
    @Mock private CuentaFondoRepository cuentaFondoRepository;

    @InjectMocks
    private CuentaAutomaticaService service;

    @Test
    @DisplayName("listarTodas: devuelve todos los conceptos completando los no configurados con null")
    void listarTodas_mezclaConfiguradasYSinAsignar() {
        CuentaContable ventas = crearCuenta(1L, "4.1.01", "Ventas", true, true);
        CuentaAutomatica caVentas = CuentaAutomatica.builder()
                .concepto(ConceptoContable.VENTAS)
                .cuentaContable(ventas)
                .build();
        when(cuentaAutomaticaRepository.findAll()).thenReturn(List.of(caVentas));

        List<CuentaAutomaticaResponse> resultado = service.listarTodas();

        assertEquals(ConceptoContable.values().length, resultado.size());

        CuentaAutomaticaResponse itemVentas = resultado.stream()
                .filter(r -> r.concepto() == ConceptoContable.VENTAS).findFirst().orElseThrow();
        assertEquals(1L, itemVentas.cuentaContableId());
        assertEquals("4.1.01", itemVentas.cuentaCodigo());

        CuentaAutomaticaResponse itemCmv = resultado.stream()
                .filter(r -> r.concepto() == ConceptoContable.CMV).findFirst().orElseThrow();
        assertNull(itemCmv.cuentaContableId());
        assertNull(itemCmv.cuentaNombre());
    }

    @Test
    @DisplayName("asignarCuenta: crea nueva asignación o actualiza una existente")
    void asignarCuenta_altaYReasignacion() {
        CuentaContable c1 = crearCuenta(1L, "1.1.04", "Mercaderías", true, true);
        CuentaContable c2 = crearCuenta(2L, "1.1.05", "Mercaderías Reventa", true, true);

        when(cuentaContableRepository.findById(1L)).thenReturn(Optional.of(c1));
        when(cuentaAutomaticaRepository.findByConcepto(ConceptoContable.MERCADERIAS)).thenReturn(Optional.empty());
        when(cuentaAutomaticaRepository.save(any(CuentaAutomatica.class))).thenAnswer(inv -> inv.getArgument(0));

        CuentaAutomaticaResponse alta = service.asignarCuenta(ConceptoContable.MERCADERIAS, 1L);
        assertEquals(1L, alta.cuentaContableId());

        CuentaAutomatica existente = CuentaAutomatica.builder()
                .concepto(ConceptoContable.MERCADERIAS).cuentaContable(c1).build();
        when(cuentaContableRepository.findById(2L)).thenReturn(Optional.of(c2));
        when(cuentaAutomaticaRepository.findByConcepto(ConceptoContable.MERCADERIAS)).thenReturn(Optional.of(existente));

        CuentaAutomaticaResponse reasignada = service.asignarCuenta(ConceptoContable.MERCADERIAS, 2L);
        assertEquals(2L, reasignada.cuentaContableId());
        assertEquals(c2, existente.getCuentaContable());
    }

    @Test
    @DisplayName("asignarCuenta: rechaza cuenta inexistente, inactiva o no imputable")
    void asignarCuenta_casosInvalidos_lanzanExcepcion() {
        when(cuentaContableRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.asignarCuenta(ConceptoContable.VENTAS, 99L));

        CuentaContable inactiva = crearCuenta(3L, "4.1", "Inactiva", false, true);
        when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(inactiva));
        assertThrows(IllegalStateException.class, () -> service.asignarCuenta(ConceptoContable.VENTAS, 3L));

        CuentaContable agrupadora = crearCuenta(4L, "4", "Ingresos", true, false);
        when(cuentaContableRepository.findById(4L)).thenReturn(Optional.of(agrupadora));
        assertThrows(IllegalStateException.class, () -> service.asignarCuenta(ConceptoContable.VENTAS, 4L));

        CuentaContable ligadaAFondo = crearCuenta(8L, "1.1.01", "Caja 1", true, true);
        when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(ligadaAFondo));
        when(cuentaFondoRepository.existsByCuentaContableId(8L)).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.asignarCuenta(ConceptoContable.VENTAS, 8L));

        verify(cuentaAutomaticaRepository, never()).save(any());
    }

    @Test
    @DisplayName("obtenerCuentaAutomaticaActiva: devuelve cuenta operable y falla si falta o está deshabilitada")
    void obtenerCuentaAutomaticaActiva_particiones() {
        when(cuentaAutomaticaRepository.findByConcepto(ConceptoContable.DIFERENCIA_CAJA)).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> service.obtenerCuentaAutomaticaActiva(ConceptoContable.DIFERENCIA_CAJA));

        CuentaContable inactiva = crearCuenta(5L, "5.1", "Diferencia", false, true);
        when(cuentaAutomaticaRepository.findByConcepto(ConceptoContable.DIFERENCIA_CAJA))
                .thenReturn(Optional.of(new CuentaAutomatica(ConceptoContable.DIFERENCIA_CAJA, inactiva)));
        assertThrows(IllegalStateException.class, () -> service.obtenerCuentaAutomaticaActiva(ConceptoContable.DIFERENCIA_CAJA));

        CuentaContable valida = crearCuenta(6L, "5.2", "Diferencia OK", true, true);
        when(cuentaAutomaticaRepository.findByConcepto(ConceptoContable.DIFERENCIA_CAJA))
                .thenReturn(Optional.of(new CuentaAutomatica(ConceptoContable.DIFERENCIA_CAJA, valida)));
        assertSame(valida, service.obtenerCuentaAutomaticaActiva(ConceptoContable.DIFERENCIA_CAJA));
    }

    @Test
    @DisplayName("obtenerIdsCuentasDeSubmayor: devuelve el conjunto de IDs configurados")
    void obtenerIdsCuentasDeSubmayor_extraeIds() {
        Set<ConceptoContable> submayores = EnumSet.of(ConceptoContable.MERCADERIAS, ConceptoContable.DEUDORES);
        when(cuentaAutomaticaRepository.findByConceptoIn(submayores)).thenReturn(List.of(
                new CuentaAutomatica(ConceptoContable.MERCADERIAS, crearCuenta(10L, "1.1.04", "Merc", true, true)),
                new CuentaAutomatica(ConceptoContable.DEUDORES, crearCuenta(11L, "1.1.03", "Deud", true, true))
        ));

        assertEquals(Set.of(10L, 11L), service.obtenerIdsCuentasDeSubmayor(submayores));
    }

    private CuentaContable crearCuenta(Long id, String codigo, String nombre, boolean activo, boolean imputable) {
        return CuentaContable.builder()
                .id(id).codigo(codigo).nombre(nombre)
                .tipo(TipoCuentaContable.ACTIVO).activo(activo).imputable(imputable)
                .build();
    }
}