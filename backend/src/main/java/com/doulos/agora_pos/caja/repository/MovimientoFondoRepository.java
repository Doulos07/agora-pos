package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MovimientoFondoRepository extends JpaRepository<MovimientoFondo, Long> {

    Optional<MovimientoFondo> findByIdempotencyKey(UUID idempotencyKey);

}
