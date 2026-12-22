package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface AsientoContableRepository extends JpaRepository<AsientoContable, Long> {

    List<AsientoContable> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);

    @EntityGraph(attributePaths = {"lineas", "lineas.cuentaContable"})
    Optional<AsientoContable> findByCompraId(Long compraId);

    @EntityGraph(attributePaths = {"lineas", "lineas.cuentaContable"})
    Optional<AsientoContable> findByVentaId(Long ventaId);

    boolean existsByReversaAsientoId(Long reversaAsientoId);

    // Trae asientos y líneas del período en orden cronológico para el Libro Diario
    @Query("""
        SELECT DISTINCT a FROM AsientoContable a
        JOIN FETCH a.usuario
        LEFT JOIN FETCH a.lineas l
        LEFT JOIN FETCH l.cuentaContable
        WHERE a.fecha >= :inicio AND a.fecha < :finExclusivo
        ORDER BY a.fecha ASC, a.id ASC, l.id ASC
    """)
    List<AsientoContable> findParaLibroDiario(
            @Param("inicio") OffsetDateTime inicio,
            @Param("finExclusivo") OffsetDateTime finExclusivo
    );
}