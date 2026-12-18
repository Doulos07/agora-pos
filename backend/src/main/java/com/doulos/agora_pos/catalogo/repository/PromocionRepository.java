package com.doulos.agora_pos.catalogo.repository;

import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface PromocionRepository extends JpaRepository<Promocion, Long> {

    @EntityGraph(attributePaths = {"categoria", "rubro", "productos", "productos.producto"})
    Optional<Promocion> findWithDetalleById(Long id);

    @EntityGraph(attributePaths = {"categoria", "rubro", "productos", "productos.producto"})
    List<Promocion> findAllByOrderByFechaInicioDesc();

    // RN-PRO-01: trae promociones activas y vigentes en el instante evaluado
    @EntityGraph(attributePaths = {"categoria", "rubro", "productos", "productos.producto"})
    @Query("""
        SELECT DISTINCT p FROM Promocion p
        WHERE p.activo = true
          AND p.fechaInicio <= :ahora
          AND (p.fechaFin IS NULL OR p.fechaFin >= :ahora)
    """)
    List<Promocion> findVigentes(@Param("ahora") OffsetDateTime ahora);
}