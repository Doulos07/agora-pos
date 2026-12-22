package com.doulos.agora_pos.clientes.repository;

import com.doulos.agora_pos.clientes.entity.Cliente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByDni(String dni);
    boolean existsByDniAndIdNot(String dni, Long id);

    // Bloqueo pesimista para actualizar saldo de forma segura ante concurrencia
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT c FROM Cliente c
        WHERE (:soloActivos = false OR c.activo = true)
          AND (:soloConDeuda = false OR c.saldo > 0)
          AND (CAST(:texto AS String) IS NULL
               OR LOWER(c.nombreCompleto) LIKE LOWER(CONCAT('%', CAST(:texto AS String), '%'))
               OR c.dni LIKE CONCAT('%', CAST(:texto AS String), '%'))
        ORDER BY c.nombreCompleto ASC
    """)
    List<Cliente> buscar(
            @Param("texto") String texto,
            @Param("soloActivos") boolean soloActivos,
            @Param("soloConDeuda") boolean soloConDeuda
    );
}