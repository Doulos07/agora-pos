package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.UsuarioSesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface UsuarioSesionRepository extends JpaRepository<UsuarioSesion, Long> {

    Optional<UsuarioSesion> findByTokenHash(String tokenHash);

    Optional<UsuarioSesion> findByTokenHashAndRevocadoEnIsNull(String tokenHash);

    @Modifying
    @Query("UPDATE UsuarioSesion s SET s.revocadoEn = :ahora WHERE s.usuario.id = :usuarioId AND s.revocadoEn IS NULL")
    void revocarTodasActivasPorUsuario(@Param("usuarioId") Long usuarioId, @Param("ahora") OffsetDateTime ahora);
}