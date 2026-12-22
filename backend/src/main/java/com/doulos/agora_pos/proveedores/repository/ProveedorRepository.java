package com.doulos.agora_pos.proveedores.repository;

import com.doulos.agora_pos.proveedores.entity.Proveedor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    boolean existsByCuit(String cuit);
    boolean existsByCuitAndIdNot(String cuit, Long id);

    // Bloqueo pesimista para actualizar saldo en compras y pagos
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Proveedor p WHERE p.id = :id")
    Optional<Proveedor> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT p FROM Proveedor p
        WHERE (:soloActivos = false OR p.activo = true)
          AND (:soloConDeuda = false OR p.saldo > 0)
          AND (CAST(:texto AS String) IS NULL
               OR LOWER(p.razonSocial) LIKE LOWER(CONCAT('%', CAST(:texto AS String), '%'))
               OR LOWER(COALESCE(p.nombreFantasia, '')) LIKE LOWER(CONCAT('%', CAST(:texto AS String), '%'))
               OR COALESCE(p.cuit, '') LIKE CONCAT('%', CAST(:texto AS String), '%'))
        ORDER BY p.razonSocial ASC
    """)
    List<Proveedor> buscar(
            @Param("texto") String texto,
            @Param("soloActivos") boolean soloActivos,
            @Param("soloConDeuda") boolean soloConDeuda
    );
}