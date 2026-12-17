package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CuentaFondoRepository extends JpaRepository<CuentaFondo, Long> {

    boolean existsByNombre(String nombre);

    // Busca el fondo vinculado a una cuenta contable (relación 1 a 1)
    Optional<CuentaFondo> findByCuentaContableId(Long cuentaContableId);

    // Verifica que la cuenta contable no esté asignada a otro fondo (RN-CON-08)
    boolean existsByCuentaContableId(Long cuentaContableId);

    boolean existsByCuentaContableIdAndActivoTrue(Long cuentaContableId);

    List<CuentaFondo> findByActivoTrue();

    // Bloquea la fila hasta el fin de la transacción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cf FROM CuentaFondo cf WHERE cf.id = :id")
    Optional<CuentaFondo> findByIdForUpdate(@Param("id") Long id);
}
