package com.doulos.agora_pos.catalogo.repository;

import com.doulos.agora_pos.catalogo.entity.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    boolean existsByPlu(Integer plu);
    boolean existsByPluAndIdNot(Integer plu, Long id);

    @EntityGraph(attributePaths = {"categoria", "rubro"})
    Optional<Producto> findWithRefsById(Long id);

    @EntityGraph(attributePaths = {"categoria", "rubro"})
    Optional<Producto> findByPluAndActivoTrue(Integer plu);

    // Bloqueo pesimista para actualizar stock_actual desde stock, ventas y compras
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"categoria", "rubro"})
    @Query("""
        SELECT p FROM Producto p
        WHERE (:soloActivos = false OR p.activo = true)
          AND (:categoriaId IS NULL OR p.categoria.id = :categoriaId)
          AND (:rubroId IS NULL OR p.rubro.id = :rubroId)
          AND (CAST(:texto AS String) IS NULL
               OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', CAST(:texto AS String), '%'))
               OR LOWER(COALESCE(p.sku, '')) LIKE LOWER(CONCAT('%', CAST(:texto AS String), '%')))
        ORDER BY p.nombre ASC
    """)
    List<Producto> buscar(
            @Param("texto") String texto,
            @Param("categoriaId") Long categoriaId,
            @Param("rubroId") Long rubroId,
            @Param("soloActivos") boolean soloActivos
    );

    // RN-STK-10: productos activos con stock igual o debajo del mínimo
    @EntityGraph(attributePaths = {"categoria", "rubro"})
    @Query("""
        SELECT p FROM Producto p
        WHERE p.activo = true AND p.controlaStock = true AND p.stockActual <= p.stockMinimo
        ORDER BY p.stockActual ASC, p.nombre ASC
    """)
    List<Producto> findParaReposicion();
}