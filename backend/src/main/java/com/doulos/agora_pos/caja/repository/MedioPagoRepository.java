package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.MedioPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedioPagoRepository extends JpaRepository<MedioPago, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<MedioPago> findByActivoTrueOrderByNombreAsc();

    List<MedioPago> findAllByOrderByNombreAsc();

    boolean existsByCuentaFondoIdAndActivoTrue(Long cuentaFondoId);
}
