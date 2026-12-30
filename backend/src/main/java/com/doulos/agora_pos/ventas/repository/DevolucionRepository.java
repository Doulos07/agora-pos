package com.doulos.agora_pos.ventas.repository;

import com.doulos.agora_pos.ventas.entity.Devolucion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    boolean existsByVentaId(Long ventaId);

    @EntityGraph(attributePaths = {"venta", "sesionCaja", "usuario", "medioPago", "items", "items.ventaItem"})
    Optional<Devolucion> findByIdempotencyKey(UUID idempotencyKey);

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {"venta", "sesionCaja", "usuario", "medioPago", "items", "items.ventaItem"})
    List<Devolucion> findByVentaIdOrderByFechaDesc(Long ventaId);

    @EntityGraph(attributePaths = {"venta", "sesionCaja", "usuario", "medioPago", "items", "items.ventaItem"})
    List<Devolucion> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);

    // RN-VEN-04: suma la cantidad ya devuelta de un VentaItem
    @Query("SELECT COALESCE(SUM(di.cantidad), 0) FROM DevolucionItem di WHERE di.ventaItem.id = :ventaItemId")
    BigDecimal sumarCantidadDevueltaPorVentaItem(@Param("ventaItemId") Long ventaItemId);

    @EntityGraph(attributePaths = {"venta", "sesionCaja", "usuario", "medioPago", "items", "items.ventaItem"})
    Optional<Devolucion> findWithDetalleById(Long id);

    // RN-VEN-04: suma el monto ya devuelto de un VentaItem para ajustar centavos residuales
    @Query("SELECT COALESCE(SUM(di.monto), 0) FROM DevolucionItem di WHERE di.ventaItem.id = :ventaItemId")
    BigDecimal sumarMontoDevueltoPorVentaItem(@Param("ventaItemId") Long ventaItemId);
}