package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface AsientoContableRepository extends JpaRepository<AsientoContable, Long> {

    // Lista asientos en un rango de fechas ordenados del más nuevo al más viejo
    List<AsientoContable> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);

}
