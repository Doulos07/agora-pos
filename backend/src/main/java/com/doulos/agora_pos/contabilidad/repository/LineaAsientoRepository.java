package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.LineaAsiento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LineaAsientoRepository extends JpaRepository<LineaAsiento, Long> {
    boolean existsByCuentaContableId(Long cuentaContableId);
}
