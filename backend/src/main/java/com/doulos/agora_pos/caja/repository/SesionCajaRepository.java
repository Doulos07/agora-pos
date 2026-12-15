package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SesionCajaRepository extends JpaRepository<SesionCaja, Long> {

    boolean existsByCajaId(Long cajaId);

    boolean existsByCajaIdAndEstado(Long cajaId, EstadoCaja estado);

    Optional<SesionCaja> findByCajaIdAndEstado(Long cajaId, EstadoCaja estado);

    // Trae caja y usuarioApertura en un solo JOIN
    @EntityGraph(attributePaths = {"caja", "usuarioApertura"})
    Optional<SesionCaja> findByUsuarioAperturaIdAndEstado(Long usuarioId, EstadoCaja estado);

    default Optional<SesionCaja> findSesionAbiertaPorUsuario(Long usuarioId) {
        return findByUsuarioAperturaIdAndEstado(usuarioId, EstadoCaja.ABIERTA);
    }
}