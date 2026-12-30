package com.doulos.agora_pos.compras.repository;

import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    @EntityGraph(attributePaths = {"proveedor", "usuario", "anuladaPorUsuario", "items", "items.producto"})
    Optional<Compra> findByIdempotencyKey(UUID idempotencyKey);

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {"proveedor", "usuario", "anuladaPorUsuario", "items", "items.producto"})
    Optional<Compra> findWithDetalleById(Long id);

    // RN-COM-01: impide duplicar comprobante solo en compras CONFIRMADAS
    boolean existsByProveedorIdAndNroComprobanteAndEstado(
            Long proveedorId, String nroComprobante, EstadoOperacion estado
    );

    // Bloqueo pesimista para pagos concurrentes y anulaciones
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Compra c WHERE c.id = :id")
    Optional<Compra> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"proveedor", "usuario"})
    List<Compra> findByProveedorIdOrderByFechaDesc(Long proveedorId);

    @EntityGraph(attributePaths = {"proveedor", "usuario"})
    List<Compra> findAllByOrderByFechaDesc();
}