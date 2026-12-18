package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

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
}