package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaFondoRepository extends JpaRepository<CuentaFondo, Long> {

    boolean existsByNombre(String nombre);

}
