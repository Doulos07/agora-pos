package com.doulos.agora_pos.catalogo.repository;

import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoCodigoRepository extends JpaRepository<ProductoCodigo, Long> {

    boolean existsByCodigo(String codigo);

    @EntityGraph(attributePaths = {"producto", "producto.categoria", "producto.rubro"})
    Optional<ProductoCodigo> findByCodigo(String codigo);

    @EntityGraph(attributePaths = {"producto"})
    List<ProductoCodigo> findByProductoIdOrderByUnidadesPorBultoAsc(Long productoId);
}