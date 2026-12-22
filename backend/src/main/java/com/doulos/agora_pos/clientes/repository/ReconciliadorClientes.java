package com.doulos.agora_pos.clientes.repository;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.domain.TipoCacheReconciliacion;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
class ReconciliadorClientes implements ReconciliadorCache {

    private static final String SQL = """
        WITH ventas_fiado AS (
            SELECT v.cliente_id, SUM(vp.monto) AS total
            FROM public.ventas v
            JOIN public.venta_pagos vp ON vp.venta_id = v.id
            JOIN public.medios_pago mp ON mp.id = vp.medio_pago_id
            WHERE v.estado = 'CONFIRMADA'
              AND v.cliente_id IS NOT NULL
              AND mp.es_cuenta_corriente = true
            GROUP BY v.cliente_id
        ),
        devoluciones_fiado AS (
            SELECT v.cliente_id, SUM(d.total) AS total
            FROM public.devoluciones d
            JOIN public.ventas v ON v.id = d.venta_id
            JOIN public.medios_pago mp ON mp.id = d.medio_pago_id
            WHERE v.cliente_id IS NOT NULL
              AND mp.es_cuenta_corriente = true
            GROUP BY v.cliente_id
        ),
        cobros AS (
            SELECT cc.cliente_id, SUM(cc.monto) AS total
            FROM public.cobros_cliente cc
            GROUP BY cc.cliente_id
        )
        SELECT c.id AS entidad_id,
               c.nombre_completo AS descripcion,
               c.saldo AS valor_cache,
               (COALESCE(vf.total, 0.00) - COALESCE(df.total, 0.00) - COALESCE(cb.total, 0.00)) AS valor_calculado
        FROM public.clientes c
        LEFT JOIN ventas_fiado vf ON vf.cliente_id = c.id
        LEFT JOIN devoluciones_fiado df ON df.cliente_id = c.id
        LEFT JOIN cobros cb ON cb.cliente_id = c.id
        WHERE c.saldo <> (COALESCE(vf.total, 0.00) - COALESCE(df.total, 0.00) - COALESCE(cb.total, 0.00))
        ORDER BY c.id
    """;

    private final JdbcClient jdbcClient;

    @Override
    public TipoCacheReconciliacion tipo() {
        return TipoCacheReconciliacion.SALDO_CLIENTE;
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