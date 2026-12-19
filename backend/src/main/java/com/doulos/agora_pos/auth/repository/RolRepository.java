package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.Rol;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @EntityGraph(attributePaths = {"permisos"})
    List<Rol> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = {"permisos"})
    Optional<Rol> findWithPermisosById(Long id);
}