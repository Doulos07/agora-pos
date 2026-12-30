package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.auth.dto.usuario.ActualizarUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.CambiarPasswordRequest;
import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.dto.usuario.EstablecerPinRequest;
import com.doulos.agora_pos.auth.dto.usuario.UsuarioResponse;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.auth.repository.UsuarioSesionRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String ROL_SUPERADMIN = "SUPERADMIN";

    private final UsuarioRepository usuarioRepository;
    private final UsuarioSesionRepository usuarioSesionRepository;
    private final RolService rolService;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(boolean soloActivos) {
        List<Usuario> lista = soloActivos
                ? usuarioRepository.findByActivoTrueOrderByNombreCompletoAsc()
                : usuarioRepository.findAllByOrderByNombreCompletoAsc();
        return lista.stream().map(UsuarioResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.fromEntity(obtenerConRoles(id));
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest dto) {
        if (usuarioRepository.existsByEmailIgnoreCase(dto.email())) {
            throw BusinessException.conflict("Ya existe un usuario registrado con el email: " + dto.email());
        }

        Set<Rol> roles = rolService.obtenerRolesPorIds(dto.rolIds());

        Usuario usuario = Usuario.builder()
                .nombreCompleto(dto.nombreCompleto().trim())
                .email(dto.email())
                .passwordHash(passwordEncoder.encode(dto.password()))
                .roles(roles)
                .build();

        usuario = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.CREAR,
                null,
                snapshot(usuario)
        );

        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional
    public UsuarioResponse editar(Long id, ActualizarUsuarioRequest dto) {
        Usuario usuario = obtenerConRoles(id);

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(dto.email(), id)) {
            throw BusinessException.conflict("Ya existe otro usuario con el email: " + dto.email());
        }

        Set<Rol> nuevosRoles = rolService.obtenerRolesPorIds(dto.rolIds());
        boolean quitaSuperadmin = usuario.isActivo()
                && usuario.tieneRol(ROL_SUPERADMIN)
                && nuevosRoles.stream().noneMatch(r -> ROL_SUPERADMIN.equalsIgnoreCase(r.getNombre()));

        if (quitaSuperadmin) {
            // Bloquea la fila del rol SUPERADMIN para serializar degradaciones concurrentes
            rolService.bloquearRolSuperadmin();
            if (usuarioRepository.countByActivoTrueAndRolesNombre(ROL_SUPERADMIN) <= 1) {
                throw BusinessException.conflict("No se puede quitar el rol SUPERADMIN al último administrador activo");
            }
        }

        Map<String, Object> datosViejos = snapshot(usuario);
        usuario.actualizarDatos(dto.nombreCompleto().trim(), dto.email(), nuevosRoles);

        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.ACTUALIZAR,
                datosViejos,
                snapshot(usuario)
        );
        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional
    public void cambiarPassword(Long id, CambiarPasswordRequest dto) {
        Usuario usuario = obtenerConRoles(id);
        usuario.cambiarPassword(passwordEncoder.encode(dto.nuevaPassword()));
        // Revoca sesiones activas para forzar re-autenticación con la nueva contraseña
        usuarioSesionRepository.revocarTodasActivasPorUsuario(id, OffsetDateTime.now(ZoneOffset.UTC));
        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.ACTUALIZAR,
                null,
                AuditoriaService.snapshot("passwordActualizada", true)
        );
    }

    @Transactional
    public void establecerPin(Long id, EstablecerPinRequest dto) {
        Usuario usuario = obtenerConRoles(id);
        boolean limpiar = dto.pin() == null || dto.pin().isBlank();
        usuario.establecerPin(limpiar ? null : passwordEncoder.encode(dto.pin()));
        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.ACTUALIZAR,
                null,
                AuditoriaService.snapshot("tienePin", !limpiar)
        );
    }

    @Transactional
    public void activar(Long id) {
        Usuario usuario = obtenerConRoles(id);
        if (usuario.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(usuario);
        usuario.activar();

        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.ACTIVAR,
                antes,
                snapshot(usuario)
        );
    }

    @Transactional
    public void desactivar(Long id, Usuario usuarioActual) {
        if (id.equals(usuarioActual.getId())) {
            throw BusinessException.conflict("No podés desactivar tu propio usuario");
        }

        Usuario usuario = obtenerConRoles(id);
        if (!usuario.isActivo()) {
            return;
        }
        if (usuario.tieneRol(ROL_SUPERADMIN)) {
            // Bloquea la fila del rol SUPERADMIN para serializar bajas concurrentes
            rolService.bloquearRolSuperadmin();
            if (usuarioRepository.countByActivoTrueAndRolesNombre(ROL_SUPERADMIN) <= 1) {
                throw BusinessException.conflict("No se puede desactivar al último SUPERADMIN activo");
            }
        }

        Map<String, Object> antes = snapshot(usuario);
        usuario.desactivar();
        // RN-SEG-03: revoca todas las sesiones activas al dar de baja al usuario
        usuarioSesionRepository.revocarTodasActivasPorUsuario(id, OffsetDateTime.now(ZoneOffset.UTC));

        auditoriaService.registrar(
                EntidadAuditada.USUARIO,
                usuario.getId(),
                AccionAuditoria.DESACTIVAR,
                antes,
                snapshot(usuario)
        );
    }

    private Usuario obtenerConRoles(Long id) {
        return usuarioRepository.findWithRolesAndPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }

    private Map<String, Object> snapshot(Usuario u) {
        List<String> roles = u.getRoles().stream().map(Rol::getNombre).sorted().toList();
        return AuditoriaService.snapshot(
                "nombreCompleto", u.getNombreCompleto(),
                "email", u.getEmail(),
                "activo", u.isActivo(),
                "roles", roles
        );
    }
}