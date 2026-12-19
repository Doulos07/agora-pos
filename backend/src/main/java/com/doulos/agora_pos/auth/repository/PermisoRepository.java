package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {

    List<Permiso> findAllByOrderByModuloAscCodigoAsc();
}