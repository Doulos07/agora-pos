package com.doulos.agora_pos.stock.repository;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
class ReconciliadorStock implements ReconciliadorCache {

    private static final String SQL = """
        SELECT p.id AS entidad_id,
               p.nombre AS descripcion,
               p.stock_actual AS valor_cache,
               COALESCE(SUM(CASE WHEN ms.direccion = 'ENTRADA' THEN ms.cantidad ELSE -ms.cantidad END), 0.000) AS valor_calculado
        FROM public.productos p
        LEFT JOIN public.movimientos_stock ms ON ms.producto_id = p.id
        GROUP BY p.id, p.nombre, p.stock_actual
        HAVING p.stock_actual <> COALESCE(SUM(CASE WHEN ms.direccion = 'ENTRADA' THEN ms.cantidad ELSE -ms.cantidad END), 0.000)
        ORDER BY p.id
    """;

    private final JdbcClient jdbcClient;

    @Override
    public TipoCacheReconciliacion tipo() {
        return TipoCacheReconciliacion.STOCK_PRODUCTO;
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