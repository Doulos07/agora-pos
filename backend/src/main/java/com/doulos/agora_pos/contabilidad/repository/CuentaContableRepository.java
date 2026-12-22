package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CuentaContableRepository extends JpaRepository<CuentaContable, Long>, JpaSpecificationExecutor<CuentaContable> {

    Optional<CuentaContable> findByIdAndActivoTrue(Long id);

    boolean existsByCodigo(String codigo);

    boolean existsByNombre(String nombre);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    boolean existsByNombreAndIdNot(String nombre, Long id);

    boolean existsByPadreId(Long padreId);

    boolean existsByPadreIdAndActivoTrue(Long padreId);
}