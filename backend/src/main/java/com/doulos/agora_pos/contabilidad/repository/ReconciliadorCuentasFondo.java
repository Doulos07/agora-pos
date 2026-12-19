package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
class ReconciliadorCuentasFondo implements ReconciliadorCache {

    private static final String SQL = """
        SELECT cf.id AS entidad_id,
               cf.nombre AS descripcion,
               cf.saldo_actual AS valor_cache,
               COALESCE(SUM(la.debe - la.haber), 0.00) AS valor_calculado
        FROM public.cuentas_fondo cf
        LEFT JOIN public.lineas_asiento la ON la.cuenta_contable_id = cf.cuenta_contable_id
        GROUP BY cf.id, cf.nombre, cf.saldo_actual
        HAVING cf.saldo_actual <> COALESCE(SUM(la.debe - la.haber), 0.00)
        ORDER BY cf.id
    """;

    private final JdbcClient jdbcClient;

    @Override
    public TipoCacheReconciliacion tipo() {
        return TipoCacheReconciliacion.CUENTA_FONDO;
    }

    @Override
    public List<DiscrepanciaCache> verificar() {
        return jdbcClient.sql(SQL)
                .query((rs, rowNum) -> DiscrepanciaCache.de(
                        tipo(),
                        rs.getLong("entidad_id"),
                        rs.getString("descripcion"),
                        rs.getBigDecimal("valor_cache"),
                        rs.getBigDecimal("valor_calculado")
                ))
                .list();
    }
}