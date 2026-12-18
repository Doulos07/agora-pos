package com.doulos.agora_pos.clientes.repository;

import com.doulos.agora_pos.clientes.entity.CobroCliente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CobroClienteRepository extends JpaRepository<CobroCliente, Long> {

    @EntityGraph(attributePaths = {"cliente", "cuentaFondo", "usuario", "sesionCaja"})
    Optional<CobroCliente> findByIdempotencyKey(UUID idempotencyKey);

    @EntityGraph(attributePaths = {"cliente", "cuentaFondo", "usuario", "sesionCaja"})
    List<CobroCliente> findByClienteIdOrderByFechaDesc(Long clienteId);
}