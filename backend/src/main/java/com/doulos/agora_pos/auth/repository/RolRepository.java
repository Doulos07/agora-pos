package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolRepository extends JpaRepository<Rol, Long> {
}
