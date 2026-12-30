package com.doulos.agora_pos.auth.repository;

import com.doulos.agora_pos.auth.entity.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Usa el índice funcional uq_usuarios_email_lower de PostgreSQL
        @Query("""
        SELECT DISTINCT u FROM Usuario u
        LEFT JOIN FETCH u.roles r
        LEFT JOIN FETCH r.permisos
        WHERE LOWER(u.email) = :email
    """)
        Optional<Usuario> findByEmailWithRolesAndPermisos(@Param("email") String email);

    @Query("""
        SELECT DISTINCT u FROM Usuario u
        LEFT JOIN FETCH u.roles r
        LEFT JOIN FETCH r.permisos
        WHERE u.id = :id
    """)
    Optional<Usuario> findWithRolesAndPermisosById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"roles"})
    List<Usuario> findAllByOrderByNombreCompletoAsc();

    @EntityGraph(attributePaths = {"roles"})
    List<Usuario> findByActivoTrueOrderByNombreCompletoAsc();

    List<Usuario> findByActivoTrueAndPinHashIsNotNullOrderByNombreCompletoAsc();

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByActivoTrueAndRolesNombre(String nombreRol);
}