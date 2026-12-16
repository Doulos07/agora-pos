package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import org.springframework.data.jpa.repository.JpaRepository;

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

}
