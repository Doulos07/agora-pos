package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubroItemResponse;
import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubrosResponse;
import com.doulos.agora_pos.ventas.repository.ReporteVentasRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class ReporteVentasService {

    private final ReporteVentasRepository reporteVentasRepository;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public LiquidacionRubrosResponse liquidacionPorRubro(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Las fechas 'desde' y 'hasta' son obligatorias");
        }
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) > RangoFechasValidator.MAX_RANGO_DIAS) {
            throw new IllegalArgumentException(
                    "El rango de fechas no puede superar los " + RangoFechasValidator.MAX_RANGO_DIAS + " días"
            );
        }

        // Convierte fechas locales a rango semiabierto respetando la zona horaria del comercio
        ZoneId zona = configuracionLocalService.obtenerZonaHoraria();
        OffsetDateTime inicio = desde.atStartOfDay(zona).toOffsetDateTime();
        OffsetDateTime finExclusivo = hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime();

        List<LiquidacionRubroItemResponse> rubros = reporteVentasRepository.obtenerLiquidacionPorRubro(inicio, finExclusivo);

        return new LiquidacionRubrosResponse(
                desde,
                hasta,
                zona.getId(),
                sumar(rubros, LiquidacionRubroItemResponse::ventasBrutas),
                sumar(rubros, LiquidacionRubroItemResponse::devoluciones),
                sumar(rubros, LiquidacionRubroItemResponse::ventasNetas),
                sumar(rubros, LiquidacionRubroItemResponse::cmvNeto),
                sumar(rubros, LiquidacionRubroItemResponse::margenBruto),
                rubros
        );
    }

    private BigDecimal sumar(
            List<LiquidacionRubroItemResponse> rubros,
            Function<LiquidacionRubroItemResponse, BigDecimal> extractor
    ) {
        return rubros.stream()
                .map(extractor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}