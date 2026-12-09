package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.UsuarioSesion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioSesionRepository extends JpaRepository<UsuarioSesion, Long> {

    Optional<UsuarioSesion> findByTokenHashAndRevocadoEnIsNull(String tokenHash);
}
