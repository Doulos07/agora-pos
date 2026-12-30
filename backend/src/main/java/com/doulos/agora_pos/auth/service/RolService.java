package com.doulos.agora_pos.auth.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.auth.dto.rol.PermisoResponse;
import com.doulos.agora_pos.auth.dto.rol.RolRequest;
import com.doulos.agora_pos.auth.dto.rol.RolResponse;
import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.repository.PermisoRepository;
import com.doulos.agora_pos.auth.repository.RolRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RolService {

    private static final String ROL_SUPERADMIN = "SUPERADMIN";

    private final RolRepository rolRepository;
    private final PermisoRepository permisoRepository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public List<RolResponse> listarRoles() {
        return rolRepository.findAllByOrderByNombreAsc().stream()
                .map(RolResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public RolResponse obtenerRol(Long id) {
        Rol rol = rolRepository.findWithPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rol no encontrado con id: " + id));
        return RolResponse.fromEntity(rol);
    }

    @Transactional(readOnly = true)
    public List<PermisoResponse> listarPermisos() {
        return permisoRepository.findAllByOrderByModuloAscCodigoAsc().stream()
                .map(PermisoResponse::fromEntity)
                .toList();
    }

    @Transactional
    public RolResponse crearRol(RolRequest dto) {
        String nombre = normalizarNombre(dto.nombre());
        if (rolRepository.existsByNombreIgnoreCase(nombre)) {
            throw BusinessException.conflict("Ya existe un rol con el nombre: " + nombre);
        }

        Set<Permiso> permisos = resolverPermisos(dto.permisoIds());
        Rol rol = Rol.builder()
                .nombre(nombre)
                .descripcion(normalizarOpcional(dto.descripcion()))
                .permisos(permisos)
                .build();

        Rol guardado = rolRepository.save(rol);
        auditoriaService.registrar(
                EntidadAuditada.ROL,
                guardado.getId(),
                AccionAuditoria.CREAR,
                null,
                snapshot(guardado)
        );
        return RolResponse.fromEntity(guardado);
    }

    @Transactional
    public RolResponse editarRol(Long id, RolRequest dto) {
        Rol rol = rolRepository.findWithPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rol no encontrado con id: " + id));

        String nombre = normalizarNombre(dto.nombre());
        boolean esSuperadmin = ROL_SUPERADMIN.equalsIgnoreCase(rol.getNombre());
        // Protege el nombre del rol base SUPERADMIN
        if (esSuperadmin && !ROL_SUPERADMIN.equals(nombre)) {
            throw BusinessException.conflict("No se puede renombrar el rol SUPERADMIN");
        }
        if (rolRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw BusinessException.conflict("Ya existe otro rol con el nombre: " + nombre);
        }

        Set<Permiso> permisos = resolverPermisos(dto.permisoIds());
        if (esSuperadmin && permisos.stream().noneMatch(p -> "usuarios:gestionar".equals(p.getCodigo()))) {
            throw BusinessException.conflict(
                    "No se puede quitar el permiso 'usuarios:gestionar' al rol SUPERADMIN"
            );
        }

        var antes = snapshot(rol);
        rol.setNombre(nombre);
        rol.setDescripcion(normalizarOpcional(dto.descripcion()));
        rol.getPermisos().clear();
        rol.getPermisos().addAll(permisos);

        auditoriaService.registrar(
                EntidadAuditada.ROL,
                rol.getId(),
                AccionAuditoria.ACTUALIZAR,
                antes,
                snapshot(rol)
        );
        return RolResponse.fromEntity(rol);
    }

    // Uso interno de UsuarioService
    @Transactional(readOnly = true)
    public Set<Rol> obtenerRolesPorIds(Set<Long> rolIds) {
        List<Rol> encontrados = rolRepository.findAllById(rolIds);
        if (encontrados.size() != rolIds.size()) {
            throw BusinessException.unprocessable("Uno o más roles indicados no existen");
        }
        return new HashSet<>(encontrados);
    }

    public void bloquearRolSuperadmin() {
        rolRepository.findByNombreForUpdate(ROL_SUPERADMIN);
    }

    private Set<Permiso> resolverPermisos(Set<Long> permisoIds) {
        List<Permiso> encontrados = permisoRepository.findAllById(permisoIds);
        if (encontrados.size() != permisoIds.size()) {
            throw BusinessException.unprocessable("Uno o más permisos indicados no existen");
        }
        return new HashSet<>(encontrados);
    }

    private String normalizarNombre(String nombre) {
        return nombre.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    private java.util.Map<String, Object> snapshot(Rol rol) {
        List<String> permisos = rol.getPermisos().stream().map(Permiso::getCodigo).sorted().toList();
        return AuditoriaService.snapshot(
                "nombre", rol.getNombre(),
                "descripcion", rol.getDescripcion(),
                "permisos", permisos
        );
    }
}