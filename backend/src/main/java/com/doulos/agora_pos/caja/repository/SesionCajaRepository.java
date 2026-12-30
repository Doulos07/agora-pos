package com.doulos.agora_pos.caja.repository;

import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SesionCajaRepository extends JpaRepository<SesionCaja, Long>, JpaSpecificationExecutor<SesionCaja> {

    @Override
    @EntityGraph(attributePaths = {"caja", "usuarioApertura", "usuarioCierre"})
    List<SesionCaja> findAll(Specification<SesionCaja> spec, Sort sort);

    boolean existsByCajaId(Long cajaId);

    boolean existsByCajaIdAndEstado(Long cajaId, EstadoCaja estado);

    boolean existsByUsuarioAperturaIdAndEstado(Long usuarioId, EstadoCaja estado);

    @EntityGraph(attributePaths = {"caja", "usuarioApertura"})
    List<SesionCaja> findByEstadoOrderByFechaAperturaAsc(EstadoCaja estado);

    // Bloqueo compartido (FOR SHARE) para impedir el cierre concurrente durante operaciones
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT s FROM SesionCaja s WHERE s.id = :id")
    Optional<SesionCaja> findByIdForShare(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT s FROM SesionCaja s WHERE s.caja.id = :cajaId AND s.estado = :estado")
    Optional<SesionCaja> findByCajaIdAndEstadoForShare(@Param("cajaId") Long cajaId, @Param("estado") EstadoCaja estado);

    // Bloqueo exclusivo (FOR UPDATE) al cerrar sesión para serializar contra operaciones activas
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SesionCaja s WHERE s.id = :id")
    Optional<SesionCaja> findByIdForUpdate(@Param("id") Long id);

    // Trae caja y usuarioApertura en un solo JOIN
    @EntityGraph(attributePaths = {"caja", "usuarioApertura"})
    Optional<SesionCaja> findByUsuarioAperturaIdAndEstado(Long usuarioId, EstadoCaja estado);

    default Optional<SesionCaja> findSesionAbiertaPorUsuario(Long usuarioId) {
        return findByUsuarioAperturaIdAndEstado(usuarioId, EstadoCaja.ABIERTA);
    }
}