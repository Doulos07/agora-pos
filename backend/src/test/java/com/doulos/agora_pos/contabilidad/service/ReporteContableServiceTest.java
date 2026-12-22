package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.dto.reporte.BalanceSumasSaldosResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroDiarioResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.LibroMayorResponse;
import com.doulos.agora_pos.contabilidad.dto.reporte.SumaSaldoItemResponse;
import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.AsientoContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.ReporteContableRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteContableServiceTest {

    @Mock private AsientoContableRepository asientoRepository;
    @Mock private CuentaContableRepository cuentaContableRepository;
    @Mock private ReporteContableRepository reporteContableRepository;
    @Mock private ConfiguracionLocalService configuracionLocalService;

    @InjectMocks private ReporteContableService service;

    private ZoneId zona;
    private LocalDate desde;
    private LocalDate hasta;
    private OffsetDateTime inicio;
    private OffsetDateTime finExclusivo;

    @BeforeEach
    void setUp() {
        zona = ZoneId.of("America/Argentina/Buenos_Aires");
        desde = LocalDate.of(2026, 12, 1);
        hasta = LocalDate.of(2026, 12, 22);
        inicio = OffsetDateTime.parse("2026-12-01T00:00:00-03:00");
        finExclusivo = OffsetDateTime.parse("2026-12-23T00:00:00-03:00");
    }

    @Test
    @DisplayName("Libro Diario: totaliza debe y haber sobre los asientos del período")
    void obtenerLibroDiario_totalizaPartidaDoble() {
        Usuario user = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        CuentaContable caja = CuentaContable.builder().id(1L).codigo("1.1.01").nombre("Caja").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        CuentaContable capital = CuentaContable.builder().id(2L).codigo("3.1.01").nombre("Capital").tipo(TipoCuentaContable.PATRIMONIO_NETO).imputable(true).activo(true).build();

        AsientoContable asiento = AsientoContable.crear(
                "Aporte", user, TipoOrigenAsiento.MANUAL, null,
                List.of(PartidaContable.debe(caja, new BigDecimal("1000.00")), PartidaContable.haber(capital, new BigDecimal("1000.00")))
        );

        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(zona);
        when(asientoRepository.findParaLibroDiario(inicio, finExclusivo)).thenReturn(List.of(asiento));

        LibroDiarioResponse res = service.obtenerLibroDiario(desde, hasta);

        assertEquals(new BigDecimal("1000.00"), res.totalDebe());
        assertEquals(new BigDecimal("1000.00"), res.totalHaber());
        assertEquals(1, res.asientos().size());
    }

    @Test
    @DisplayName("Libro Mayor: calcula saldo anterior y saldo acumulado según naturaleza (ACTIVO vs PASIVO)")
    void obtenerLibroMayor_saldoAnteriorYAcumuladoPorNaturaleza() {
        CuentaContable caja = CuentaContable.builder().id(1L).codigo("1.1.01").nombre("Caja").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        CuentaContable prov = CuentaContable.builder().id(2L).codigo("2.1.01").nombre("Proveedores").tipo(TipoCuentaContable.PASIVO).imputable(true).activo(true).build();

        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(zona);

        // Cuenta ACTIVO (deudora): saldo previo $500 + debe $300 - haber $100 = $700
        when(cuentaContableRepository.findById(1L)).thenReturn(Optional.of(caja));
        when(reporteContableRepository.obtenerTotalesPrevios(1L, inicio))
                .thenReturn(new ReporteContableRepository.TotalesCuenta(new BigDecimal("500.00"), BigDecimal.ZERO));
        when(reporteContableRepository.obtenerMovimientosMayor(1L, inicio, finExclusivo)).thenReturn(List.of(
                new ReporteContableRepository.MovimientoMayorRow(10L, inicio.plusHours(1), "Ingreso", new BigDecimal("300.00"), BigDecimal.ZERO),
                new ReporteContableRepository.MovimientoMayorRow(11L, inicio.plusHours(2), "Gasto", BigDecimal.ZERO, new BigDecimal("100.00"))
        ));

        LibroMayorResponse mayorCaja = service.obtenerLibroMayor(1L, desde, hasta);
        assertEquals(new BigDecimal("500.00"), mayorCaja.saldoAnterior());
        assertEquals(new BigDecimal("800.00"), mayorCaja.movimientos().get(0).saldoAcumulado());
        assertEquals(new BigDecimal("700.00"), mayorCaja.saldoFinal());

        // Cuenta PASIVO (acreedora): saldo previo $200 + haber $400 - debe $150 = $450
        when(cuentaContableRepository.findById(2L)).thenReturn(Optional.of(prov));
        when(reporteContableRepository.obtenerTotalesPrevios(2L, inicio))
                .thenReturn(new ReporteContableRepository.TotalesCuenta(BigDecimal.ZERO, new BigDecimal("200.00")));
        when(reporteContableRepository.obtenerMovimientosMayor(2L, inicio, finExclusivo)).thenReturn(List.of(
                new ReporteContableRepository.MovimientoMayorRow(12L, inicio.plusHours(3), "Compra", BigDecimal.ZERO, new BigDecimal("400.00")),
                new ReporteContableRepository.MovimientoMayorRow(13L, inicio.plusHours(4), "Pago", new BigDecimal("150.00"), BigDecimal.ZERO)
        ));

        LibroMayorResponse mayorProv = service.obtenerLibroMayor(2L, desde, hasta);
        assertEquals(new BigDecimal("200.00"), mayorProv.saldoAnterior());
        assertEquals(new BigDecimal("600.00"), mayorProv.movimientos().get(0).saldoAcumulado());
        assertEquals(new BigDecimal("450.00"), mayorProv.saldoFinal());
    }

    @Test
    @DisplayName("Libro Mayor y rangos: rechaza cuenta inexistente (404), agrupadora (422) y rango invertido (400)")
    void validacionesDeError() {
        assertThrows(IllegalArgumentException.class, () -> service.obtenerLibroDiario(hasta, desde));
        assertThrows(IllegalArgumentException.class, () -> service.obtenerBalanceSumasSaldos(null, hasta));

        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(zona);
        when(cuentaContableRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.obtenerLibroMayor(99L, desde, hasta));

        CuentaContable agrupadora = CuentaContable.builder().id(3L).codigo("1").nombre("Activo").tipo(TipoCuentaContable.ACTIVO).imputable(false).activo(true).build();
        when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(agrupadora));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.obtenerLibroMayor(3L, desde, hasta)).getStatus());
    }

    @Test
    @DisplayName("Sumas y Saldos: clasifica saldo deudor/acreedor y cierra partida doble")
    void obtenerBalanceSumasSaldos_cuadraSumasYSaldos() {
        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(zona);
        when(reporteContableRepository.obtenerSumasYSaldos(inicio, finExclusivo)).thenReturn(List.of(
                SumaSaldoItemResponse.de(1L, "1.1.01", "Caja", TipoCuentaContable.ACTIVO, new BigDecimal("1000.00"), new BigDecimal("200.00")),
                SumaSaldoItemResponse.de(2L, "3.1.01", "Capital", TipoCuentaContable.PATRIMONIO_NETO, BigDecimal.ZERO.setScale(2), new BigDecimal("800.00"))
        ));

        BalanceSumasSaldosResponse res = service.obtenerBalanceSumasSaldos(desde, hasta);

        assertEquals(new BigDecimal("1000.00"), res.totalSumaDebe());
        assertEquals(new BigDecimal("1000.00"), res.totalSumaHaber());
        assertEquals(new BigDecimal("800.00"), res.totalSaldoDeudor());
        assertEquals(new BigDecimal("800.00"), res.totalSaldoAcreedor());
    }
}