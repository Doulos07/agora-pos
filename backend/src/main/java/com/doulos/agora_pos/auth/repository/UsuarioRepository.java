package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Trae usuario, roles y permisos en una sola consulta para el login
    @Query("""
        SELECT DISTINCT u FROM Usuario u
        LEFT JOIN FETCH u.roles r
        LEFT JOIN FETCH r.permisos
        WHERE u.email = :email
    """)
    Optional<Usuario> findByEmailWithRolesAndPermisos(@Param("email") String email);

    boolean existsByEmail(String email);
}
