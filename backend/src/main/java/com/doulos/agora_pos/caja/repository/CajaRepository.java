package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CajaRepository extends JpaRepository<Caja, Long> {
    @Override
    @EntityGraph(attributePaths = "cuentaFondo")
    List<Caja> findAll();

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByCuentaFondoId(Long cuentaFondoId);

    // Válida que no exista en otro registro distinto al ID actual
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByCuentaFondoIdAndIdNot(Long cuentaFondoId, Long id);

    Optional<Caja> findByCuentaFondoId(Long cuentaFondoId);

    boolean existsByCuentaFondoIdAndActivoTrue(Long cuentaFondoId);
}
