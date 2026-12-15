package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.Caja;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CajaRepository extends JpaRepository<Caja, Long> {
    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByCuentaFondoId(Long cuentaFondoId);

    // Válida que no exista en otro registro distinto al ID actual
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByCuentaFondoIdAndIdNot(Long cuentaFondoId, Long id);
}
