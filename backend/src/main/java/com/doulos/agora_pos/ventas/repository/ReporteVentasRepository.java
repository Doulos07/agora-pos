package com.doulos.agora_pos.ventas.repository;

import com.doulos.agora_pos.ventas.dto.reporte.LiquidacionRubroItemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReporteVentasRepository {

    // Agrupa ventas confirmadas y devoluciones por rubro en rango semiabierto [inicio, finExclusivo)
    private static final String SQL_LIQUIDACION_RUBROS = """
        WITH ventas_rubro AS (
            SELECT vi.rubro_id,
                   SUM(vi.subtotal) AS ventas_brutas,
                   SUM(ROUND(vi.cantidad_unidades * vi.costo_unitario, 2)) AS cmv_ventas
            FROM public.ventas v
            JOIN public.venta_items vi ON vi.venta_id = v.id
            WHERE v.estado = 'CONFIRMADA'
              AND v.fecha >= :inicio
              AND v.fecha < :finExclusivo
            GROUP BY vi.rubro_id
        ),
        devoluciones_rubro AS (
            SELECT vi.rubro_id,
                   SUM(di.monto) AS total_devoluciones,
                   SUM(CASE WHEN di.reingresa_stock
                            THEN ROUND(di.cantidad_unidades * vi.costo_unitario, 2)
                            ELSE 0.00 END) AS cmv_devoluciones
            FROM public.devoluciones d
            JOIN public.devolucion_items di ON di.devolucion_id = d.id
            JOIN public.venta_items vi ON vi.id = di.venta_item_id
            WHERE d.fecha >= :inicio
              AND d.fecha < :finExclusivo
            GROUP BY vi.rubro_id
        )
        SELECT r.id AS rubro_id,
               r.nombre AS rubro_nombre,
               COALESCE(vr.ventas_brutas, 0.00) AS ventas_brutas,
               COALESCE(dr.total_devoluciones, 0.00) AS devoluciones,
               (COALESCE(vr.cmv_ventas, 0.00) - COALESCE(dr.cmv_devoluciones, 0.00)) AS cmv_neto
        FROM public.rubros r
        LEFT JOIN ventas_rubro vr ON vr.rubro_id = r.id
        LEFT JOIN devoluciones_rubro dr ON dr.rubro_id = r.id
        WHERE vr.rubro_id IS NOT NULL OR dr.rubro_id IS NOT NULL
        ORDER BY r.nombre ASC
    """;

    private final JdbcClient jdbcClient;

    public List<LiquidacionRubroItemResponse> obtenerLiquidacionPorRubro(
            OffsetDateTime inicio, OffsetDateTime finExclusivo
    ) {
        return jdbcClient.sql(SQL_LIQUIDACION_RUBROS)
                .param("inicio", inicio)
                .param("finExclusivo", finExclusivo)
                .query((rs, rowNum) -> LiquidacionRubroItemResponse.de(
                        rs.getLong("rubro_id"),
                        rs.getString("rubro_nombre"),
                        rs.getBigDecimal("ventas_brutas").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("devoluciones").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("cmv_neto").setScale(2, RoundingMode.HALF_UP)
                ))
                .list();
    }
}