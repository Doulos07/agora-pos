package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoFondoRepository extends JpaRepository<MovimientoFondo, Long> {

    Optional<MovimientoFondo> findByIdempotencyKey(UUID idempotencyKey);

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {
            "cuentaFondoOrigen",
            "cuentaFondoDestino",
            "cuentaContableContrapartida",
            "sesionCaja",
            "usuario"
    })
    @Query("""
            SELECT m FROM MovimientoFondo m
            WHERE m.fecha BETWEEN :desde AND :hasta
              AND (:tipo IS NULL OR m.tipo = :tipo)
              AND (:cuentaFondoId IS NULL
                   OR m.cuentaFondoOrigen.id = :cuentaFondoId
                   OR m.cuentaFondoDestino.id = :cuentaFondoId)
            ORDER BY m.fecha DESC
            """)
    List<MovimientoFondo> buscarPorFiltros(
            @Param("desde") OffsetDateTime desde,
            @Param("hasta") OffsetDateTime hasta,
            @Param("tipo") TipoMovimientoFondo tipo,
            @Param("cuentaFondoId") Long cuentaFondoId
    );
}
