package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReconciliacionServiceTest {

    @Mock private ReconciliadorCache reconciliadorFondos;
    @Mock private ReconciliadorCache reconciliadorStock;

    @Test
    @DisplayName("obtenerUltimoReporte: está vacío antes de la primera ejecución y se actualiza luego")
    void ejecutarAhora_sinDiscrepancias_reportaConsistenteYGuardaUltimo() {
        when(reconciliadorFondos.verificar()).thenReturn(List.of());
        when(reconciliadorStock.verificar()).thenReturn(List.of());

        ReconciliacionService service = new ReconciliacionService(List.of(reconciliadorFondos, reconciliadorStock));

        assertTrue(service.obtenerUltimoReporte().isEmpty());

        ReporteReconciliacionResponse reporte = service.ejecutarAhora();

        assertTrue(reporte.consistente());
        assertEquals(0, reporte.totalDiscrepancias());
        assertNotNull(reporte.ejecutadoEn());
        assertEquals(reporte, service.obtenerUltimoReporte().orElseThrow());
    }

    @Test
    @DisplayName("ejecutarAhora: combina discrepancias de todos los reconciliadores y calcula diferencia exacta")
    void ejecutarAhora_conDiscrepancias_combinaResultados() {
        DiscrepanciaCache d1 = DiscrepanciaCache.de(
                TipoCacheReconciliacion.CUENTA_FONDO, 1L, "Caja 1",
                new BigDecimal("1000.00"), new BigDecimal("950.00")
        );
        DiscrepanciaCache d2 = DiscrepanciaCache.de(
                TipoCacheReconciliacion.STOCK_PRODUCTO, 5L, "Arroz 1kg",
                new BigDecimal("8.000"), new BigDecimal("10.000")
        );

        when(reconciliadorFondos.verificar()).thenReturn(List.of(d1));
        when(reconciliadorStock.verificar()).thenReturn(List.of(d2));

        ReconciliacionService service = new ReconciliacionService(List.of(reconciliadorFondos, reconciliadorStock));
        ReporteReconciliacionResponse reporte = service.ejecutarAhora();

        assertFalse(reporte.consistente());
        assertEquals(2, reporte.totalDiscrepancias());
        assertEquals(0, new BigDecimal("50.00").compareTo(reporte.discrepancias().get(0).diferencia()));
        assertEquals(0, new BigDecimal("-2.000").compareTo(reporte.discrepancias().get(1).diferencia()));
    }

    @Test
    @DisplayName("ejecutarDiaria: ejecuta la verificación programada y persiste el último reporte en memoria")
    void ejecutarDiaria_actualizaUltimoReporte() {
        when(reconciliadorFondos.verificar()).thenReturn(List.of());

        ReconciliacionService service = new ReconciliacionService(List.of(reconciliadorFondos));
        service.ejecutarDiaria();

        verify(reconciliadorFondos).verificar();
        assertTrue(service.obtenerUltimoReporte().isPresent());
        assertTrue(service.obtenerUltimoReporte().get().consistente());
    }
}