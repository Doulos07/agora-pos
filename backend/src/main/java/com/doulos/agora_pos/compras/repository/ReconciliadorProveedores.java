package com.doulos.agora_pos.compras.repository;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
class ReconciliadorProveedores implements ReconciliadorCache {

    private static final String SQL = """
        WITH compras_confirmadas AS (
            SELECT c.proveedor_id, SUM(c.total) AS total
            FROM public.compras c
            WHERE c.estado = 'CONFIRMADA'
            GROUP BY c.proveedor_id
        ),
        pagos AS (
            SELECT c.proveedor_id, SUM(cp.monto) AS total
            FROM public.compra_pagos cp
            JOIN public.compras c ON c.id = cp.compra_id
            WHERE c.estado = 'CONFIRMADA'
            GROUP BY c.proveedor_id
        )
        SELECT p.id AS entidad_id,
               p.razon_social AS descripcion,
               p.saldo AS valor_cache,
               (COALESCE(cc.total, 0.00) - COALESCE(pg.total, 0.00)) AS valor_calculado
        FROM public.proveedores p
        LEFT JOIN compras_confirmadas cc ON cc.proveedor_id = p.id
        LEFT JOIN pagos pg ON pg.proveedor_id = p.id
        WHERE p.saldo <> (COALESCE(cc.total, 0.00) - COALESCE(pg.total, 0.00))
        ORDER BY p.id
    """;

    private final JdbcClient jdbcClient;

    @Override
    public TipoCacheReconciliacion tipo() {
        return TipoCacheReconciliacion.SALDO_PROVEEDOR;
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