package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.LineaAsientoResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.*;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.repository.AsientoContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.ReporteContableRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class ReporteContableService {

    private final AsientoContableRepository asientoRepository;
    private final CuentaContableRepository cuentaContableRepository;
    private final ReporteContableRepository reporteContableRepository;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public LibroDiarioResponse obtenerLibroDiario(LocalDate desde, LocalDate hasta) {
        RangoPeriodo rango = resolverRango(desde, hasta);

        List<AsientoContableDetailResponse> asientos = asientoRepository
                .findParaLibroDiario(rango.inicio(), rango.finExclusivo()).stream()
                .map(AsientoContableDetailResponse::fromEntity)
                .toList();

        BigDecimal totalDebe = BigDecimal.ZERO;
        BigDecimal totalHaber = BigDecimal.ZERO;
        for (AsientoContableDetailResponse asiento : asientos) {
            for (LineaAsientoResponse linea : asiento.lineas()) {
                totalDebe = totalDebe.add(linea.debe());
                totalHaber = totalHaber.add(linea.haber());
            }
        }

        return new LibroDiarioResponse(
                desde, hasta, rango.zona().getId(),
                totalDebe.setScale(2, RoundingMode.HALF_UP),
                totalHaber.setScale(2, RoundingMode.HALF_UP),
                asientos
        );
    }

    @Transactional(readOnly = true)
    public LibroMayorResponse obtenerLibroMayor(Long cuentaContableId, LocalDate desde, LocalDate hasta) {
        RangoPeriodo rango = resolverRango(desde, hasta);

        CuentaContable cuenta = cuentaContableRepository.findById(cuentaContableId)
                .orElseThrow(() -> new EntityNotFoundException("La cuenta contable no existe: " + cuentaContableId));
        if (!cuenta.isImputable()) {
            throw BusinessException.unprocessable("Una cuenta agrupadora no tiene movimientos propios en el libro mayor");
        }

        ReporteContableRepository.TotalesCuenta previos =
                reporteContableRepository.obtenerTotalesPrevios(cuentaContableId, rango.inicio());
        BigDecimal saldoAnterior = cuenta.getTipo().calcularSaldo(previos.debe(), previos.haber())
                .setScale(2, RoundingMode.HALF_UP);

        List<ReporteContableRepository.MovimientoMayorRow> filas =
                reporteContableRepository.obtenerMovimientosMayor(cuentaContableId, rango.inicio(), rango.finExclusivo());

        BigDecimal acumulado = saldoAnterior;
        BigDecimal totalDebe = BigDecimal.ZERO;
        BigDecimal totalHaber = BigDecimal.ZERO;
        List<LibroMayorMovimientoResponse> movimientos = new ArrayList<>();

        for (ReporteContableRepository.MovimientoMayorRow fila : filas) {
            // Acumula el saldo línea por línea según la naturaleza de la cuenta
            BigDecimal variacion = cuenta.getTipo().calcularSaldo(fila.debe(), fila.haber());
            acumulado = acumulado.add(variacion).setScale(2, RoundingMode.HALF_UP);
            totalDebe = totalDebe.add(fila.debe());
            totalHaber = totalHaber.add(fila.haber());
            movimientos.add(new LibroMayorMovimientoResponse(
                    fila.asientoId(), fila.fecha(), fila.descripcion(), fila.debe(), fila.haber(), acumulado
            ));
        }

        return new LibroMayorResponse(
                cuenta.getId(), cuenta.getCodigo(), cuenta.getNombre(), cuenta.getTipo(),
                desde, hasta, rango.zona().getId(),
                saldoAnterior,
                totalDebe.setScale(2, RoundingMode.HALF_UP),
                totalHaber.setScale(2, RoundingMode.HALF_UP),
                acumulado,
                movimientos
        );
    }

    @Transactional(readOnly = true)
    public BalanceSumasSaldosResponse obtenerBalanceSumasSaldos(LocalDate desde, LocalDate hasta) {
        RangoPeriodo rango = resolverRango(desde, hasta);
        List<SumaSaldoItemResponse> cuentas =
                reporteContableRepository.obtenerSumasYSaldos(rango.inicio(), rango.finExclusivo());

        return new BalanceSumasSaldosResponse(
                desde, hasta, rango.zona().getId(),
                sumar(cuentas, SumaSaldoItemResponse::sumaDebe),
                sumar(cuentas, SumaSaldoItemResponse::sumaHaber),
                sumar(cuentas, SumaSaldoItemResponse::saldoDeudor),
                sumar(cuentas, SumaSaldoItemResponse::saldoAcreedor),
                cuentas
        );
    }

    private RangoPeriodo resolverRango(LocalDate desde, LocalDate hasta) {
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
        ZoneId zona = configuracionLocalService.obtenerZonaHoraria();
        OffsetDateTime inicio = desde.atStartOfDay(zona).toOffsetDateTime();
        OffsetDateTime finExclusivo = hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
        return new RangoPeriodo(zona, inicio, finExclusivo);
    }

    private BigDecimal sumar(List<SumaSaldoItemResponse> items, Function<SumaSaldoItemResponse, BigDecimal> extractor) {
        return items.stream()
                .map(extractor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private record RangoPeriodo(ZoneId zona, OffsetDateTime inicio, OffsetDateTime finExclusivo) {}
}