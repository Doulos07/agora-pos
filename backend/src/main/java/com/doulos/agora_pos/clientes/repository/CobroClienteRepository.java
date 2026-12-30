package com.doulos.agora_pos.clientes.repository;

import com.doulos.agora_pos.clientes.entity.CobroCliente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CobroClienteRepository extends JpaRepository<CobroCliente, Long> {

    @EntityGraph(attributePaths = {"cliente", "cuentaFondo", "usuario", "sesionCaja"})
    Optional<CobroCliente> findByIdempotencyKey(UUID idempotencyKey);

    @Query(value = "SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) AS _lock", nativeQuery = true)
    Integer adquirirLockIdempotencia(@Param("key") String key);

    @EntityGraph(attributePaths = {"cliente", "cuentaFondo", "usuario", "sesionCaja"})
    List<CobroCliente> findByClienteIdOrderByFechaDesc(Long clienteId);
}