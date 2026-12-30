package com.doulos.agora_pos.compras.repository;

import com.doulos.agora_pos.compras.entity.CompraPago;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompraPagoRepository extends JpaRepository<CompraPago, Long> {

    @EntityGraph(attributePaths = {"compra", "cuentaFondo", "usuario", "sesionCaja"})
    Optional<CompraPago> findByIdempotencyKey(UUID idempotencyKey);

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {"cuentaFondo", "usuario", "sesionCaja"})
    List<CompraPago> findByCompraIdOrderByFechaAsc(Long compraId);

    @Query("SELECT COALESCE(SUM(p.monto), 0) FROM CompraPago p WHERE p.compra.id = :compraId")
    BigDecimal sumarPagosPorCompra(@Param("compraId") Long compraId);
}