package com.doulos.agora_pos.pedidos.repository;

import com.doulos.agora_pos.pedidos.entity.Pedido;
import com.doulos.agora_pos.pedidos.entity.enums.EstadoPedido;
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

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {"cliente", "usuario", "items", "items.producto"})
    Optional<Pedido> findByIdempotencyKey(UUID idempotencyKey);

    @EntityGraph(attributePaths = {"cliente", "usuario", "items", "items.producto"})
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findWithDetalleById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"cliente", "usuario", "items", "items.producto"})
    @Query("""
            SELECT p FROM Pedido p
            WHERE p.fechaCreacion >= :desde
              AND p.fechaCreacion <= :hasta
              AND (:estado IS NULL OR p.estado = :estado)
              AND (:clienteId IS NULL OR p.cliente.id = :clienteId)
            ORDER BY p.fechaCreacion DESC, p.id DESC
            """)
    List<Pedido> buscarPorFiltros(
            @Param("desde") OffsetDateTime desde,
            @Param("hasta") OffsetDateTime hasta,
            @Param("estado") EstadoPedido estado,
            @Param("clienteId") Long clienteId
    );
}
