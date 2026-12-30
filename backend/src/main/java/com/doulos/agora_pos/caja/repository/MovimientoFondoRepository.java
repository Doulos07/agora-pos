package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimientoFondoRepository extends JpaRepository<MovimientoFondo, Long> {

    Optional<MovimientoFondo> findByIdempotencyKey(UUID idempotencyKey);

    @EntityGraph(attributePaths = {
            "cuentaFondoOrigen",
            "cuentaFondoDestino",
            "cuentaContableContrapartida",
            "sesionCaja",
            "usuario"
    })
    List<MovimientoFondo> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);

}
