package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.dto.reporte.SumaSaldoItemResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReporteContableRepository {

    private static final String SQL_SALDO_PREVIO = """
        SELECT COALESCE(SUM(la.debe), 0.00) AS total_debe,
               COALESCE(SUM(la.haber), 0.00) AS total_haber
        FROM public.lineas_asiento la
        JOIN public.asientos_contables a ON a.id = la.asiento_id
        WHERE la.cuenta_contable_id = :cuentaId
          AND a.fecha < :inicio
    """;

    private static final String SQL_MOVIMIENTOS_MAYOR = """
        SELECT a.id AS asiento_id,
               a.fecha,
               a.descripcion,
               la.debe,
               la.haber
        FROM public.lineas_asiento la
        JOIN public.asientos_contables a ON a.id = la.asiento_id
        WHERE la.cuenta_contable_id = :cuentaId
          AND a.fecha >= :inicio
          AND a.fecha < :finExclusivo
        ORDER BY a.fecha ASC, a.id ASC, la.id ASC
    """;

    private static final String SQL_SUMAS_Y_SALDOS = """
        SELECT cc.id AS cuenta_id,
               cc.codigo,
               cc.nombre,
               cc.tipo,
               SUM(la.debe) AS suma_debe,
               SUM(la.haber) AS suma_haber
        FROM public.lineas_asiento la
        JOIN public.asientos_contables a ON a.id = la.asiento_id
        JOIN public.cuentas_contables cc ON cc.id = la.cuenta_contable_id
        WHERE a.fecha >= :inicio
          AND a.fecha < :finExclusivo
        GROUP BY cc.id, cc.codigo, cc.nombre, cc.tipo
        ORDER BY cc.codigo ASC
    """;

    private final JdbcClient jdbcClient;

    public TotalesCuenta obtenerTotalesPrevios(Long cuentaId, OffsetDateTime inicio) {
        return jdbcClient.sql(SQL_SALDO_PREVIO)
                .param("cuentaId", cuentaId)
                .param("inicio", inicio)
                .query((rs, rowNum) -> new TotalesCuenta(
                        rs.getBigDecimal("total_debe").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("total_haber").setScale(2, RoundingMode.HALF_UP)
                ))
                .single();
    }

    public List<MovimientoMayorRow> obtenerMovimientosMayor(
            Long cuentaId, OffsetDateTime inicio, OffsetDateTime finExclusivo
    ) {
        return jdbcClient.sql(SQL_MOVIMIENTOS_MAYOR)
                .param("cuentaId", cuentaId)
                .param("inicio", inicio)
                .param("finExclusivo", finExclusivo)
                .query((rs, rowNum) -> new MovimientoMayorRow(
                        rs.getLong("asiento_id"),
                        rs.getObject("fecha", OffsetDateTime.class),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("debe").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("haber").setScale(2, RoundingMode.HALF_UP)
                ))
                .list();
    }

    public List<SumaSaldoItemResponse> obtenerSumasYSaldos(OffsetDateTime inicio, OffsetDateTime finExclusivo) {
        return jdbcClient.sql(SQL_SUMAS_Y_SALDOS)
                .param("inicio", inicio)
                .param("finExclusivo", finExclusivo)
                .query((rs, rowNum) -> SumaSaldoItemResponse.de(
                        rs.getLong("cuenta_id"),
                        rs.getString("codigo"),
                        rs.getString("nombre"),
                        TipoCuentaContable.valueOf(rs.getString("tipo")),
                        rs.getBigDecimal("suma_debe").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("suma_haber").setScale(2, RoundingMode.HALF_UP)
                ))
                .list();
    }

    public record TotalesCuenta(BigDecimal debe, BigDecimal haber) {}

    public record MovimientoMayorRow(
            Long asientoId, OffsetDateTime fecha, String descripcion, BigDecimal debe, BigDecimal haber
    ) {}
}