package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubroItemResponse;
import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubrosResponse;
import com.doulos.agora_pos.ventas.repository.ReporteVentasRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteVentasServiceTest {

    @Mock private ReporteVentasRepository reporteVentasRepository;
    @Mock private ConfiguracionLocalService configuracionLocalService;

    @InjectMocks private ReporteVentasService service;

    @Test
    @DisplayName("REP-CON-01: convierte rango a zona horaria del local y totaliza rubros")
    void liquidacionPorRubro_convierteZonaHorariaYTotaliza() {
        ZoneId zonaArt = ZoneId.of("America/Argentina/Buenos_Aires");
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 22);
        OffsetDateTime esperadoInicio = OffsetDateTime.parse("2026-12-01T00:00:00-03:00");
        OffsetDateTime esperadoFin = OffsetDateTime.parse("2026-12-23T00:00:00-03:00");

        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(zonaArt);
        when(reporteVentasRepository.obtenerLiquidacionPorRubro(esperadoInicio, esperadoFin)).thenReturn(List.of(
                LiquidacionRubroItemResponse.de(1L, "Almacén", new BigDecimal("5000.00"), new BigDecimal("500.00"), new BigDecimal("2700.00")),
                LiquidacionRubroItemResponse.de(2L, "Verdulería", new BigDecimal("2000.00"), BigDecimal.ZERO, new BigDecimal("1000.00"))
        ));

        LiquidacionRubrosResponse res = service.liquidacionPorRubro(desde, hasta);

        assertEquals("America/Argentina/Buenos_Aires", res.zonaHoraria());
        assertEquals(new BigDecimal("7000.00"), res.totalVentasBrutas());
        assertEquals(new BigDecimal("500.00"), res.totalDevoluciones());
        assertEquals(new BigDecimal("6500.00"), res.totalVentasNetas());
        assertEquals(new BigDecimal("3700.00"), res.totalCmvNeto());
        assertEquals(new BigDecimal("2800.00"), res.totalMargenBruto());
        assertEquals(2, res.rubros().size());
    }

    @Test
    @DisplayName("REP-CON-01: rechaza rango invertido o fechas nulas con IllegalArgumentException")
    void liquidacionPorRubro_rangoInvalido_lanzaIllegalArgument() {
        LocalDate hoy = LocalDate.of(2026, 12, 22);

        assertThrows(IllegalArgumentException.class, () -> service.liquidacionPorRubro(hoy, hoy.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.liquidacionPorRubro(null, hoy));
        assertThrows(IllegalArgumentException.class, () -> service.liquidacionPorRubro(hoy, null));
        verifyNoInteractions(configuracionLocalService, reporteVentasRepository);
    }
}