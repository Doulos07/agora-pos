package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CuentaContableRepository extends JpaRepository<CuentaContable, Long> {

    Optional<CuentaContable> findByIdAndActivoTrue(Long id);

    // Para crear
    boolean existsByCodigo(String codigo);

    // Para editar: busca si existe OTRA cuenta (id != cuentaId) con ese código
    boolean existsByCodigoAndIdNot(String codigo, Long id);

    boolean existsByPadreIdAndActivoTrue(Long padreId);
}