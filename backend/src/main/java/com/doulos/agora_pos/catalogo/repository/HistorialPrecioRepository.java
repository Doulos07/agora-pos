package com.doulos.agora_pos.catalogo.repository;

import com.doulos.agora_pos.catalogo.entity.HistorialPrecio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialPrecioRepository extends JpaRepository<HistorialPrecio, Long> {

    @EntityGraph(attributePaths = {"usuario"})
    List<HistorialPrecio> findByProductoIdOrderByFechaDesc(Long productoId);
}