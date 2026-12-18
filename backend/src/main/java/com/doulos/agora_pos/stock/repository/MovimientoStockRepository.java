package com.doulos.agora_pos.stock.repository;

import com.doulos.agora_pos.stock.entity.MovimientoStock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    @EntityGraph(attributePaths = {"producto", "usuario"})
    List<MovimientoStock> findByProductoIdOrderByFechaDesc(Long productoId);
}