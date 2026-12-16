package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CuentaContableRepository extends JpaRepository<CuentaContable, Long>, JpaSpecificationExecutor<CuentaContable> {

    Optional<CuentaContable> findByIdAndActivoTrue(Long id);

    // Para crear
    boolean existsByCodigo(String codigo);
    boolean existsByNombre(String nombre);

    // Para editar: busca si existe OTRA cuenta (id != cuentaId) con ese código
    boolean existsByCodigoAndIdNot(String codigo, Long id);

    boolean existsByPadreIdAndActivoTrue(Long padreId);

    /*
    @Query("""
    SELECT c FROM CuentaContable c
    WHERE (:tipo IS NULL OR c.tipo = :tipo)
        AND (:imputable IS NULL OR c.imputable = :imputable)
        AND (:activo IS NULL OR c.activo = :activo)
    ORDER BY c.codigo ASC
""")
    List<CuentaContable> buscarConFiltro(
            @Param("tipo") TipoCuentaContable cuenta,
            @Param("imputable") Boolean imputable,
            @Param("activo") Boolean activo
            );

     */
}