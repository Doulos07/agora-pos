package com.doulos.agora_pos.ventas.repository;

import com.doulos.agora_pos.ventas.entity.Venta;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    Optional<Venta> findByIdempotencyKey(UUID idempotencyKey);

    // Bloqueo pesimista para anulaciones y devoluciones concurrentes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Venta v WHERE v.id = :id")
    Optional<Venta> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"sesionCaja", "sesionCaja.caja", "usuario", "cliente", "anuladaPorUsuario"})
    List<Venta> findBySesionCajaIdOrderByFechaDesc(Long sesionCajaId);

    @EntityGraph(attributePaths = {"sesionCaja", "sesionCaja.caja", "usuario", "cliente", "anuladaPorUsuario"})
    List<Venta> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);
}