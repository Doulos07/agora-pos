package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.UsuarioSesion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface UsuarioSesionRepository extends JpaRepository<UsuarioSesion, Long> {

    // Bloquea la fila de sesión para evitar rotaciones concurrentes del mismo refresh token
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM UsuarioSesion s WHERE s.tokenHash = :tokenHash")
    Optional<UsuarioSesion> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    Optional<UsuarioSesion> findByTokenHashAndRevocadoEnIsNull(String tokenHash);

    // Flush previo para no perder cambios pendientes y clear posterior para evitar entidades obsoletas en L1
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE UsuarioSesion s
        SET s.revocadoEn = :ahora
        WHERE s.usuario.id = :usuarioId
          AND s.revocadoEn IS NULL
    """)
    int revocarTodasActivasPorUsuario(@Param("usuarioId") Long usuarioId, @Param("ahora") OffsetDateTime ahora);
}