package com.doulos.agora_pos.auth.dto.rol;

import com.doulos.agora_pos.auth.entity.Rol;

import java.util.Comparator;
import java.util.List;

public record RolResponse(
        Long id,
        String nombre,
        String descripcion,
        List<PermisoResponse> permisos
) {
    public static RolResponse fromEntity(Rol r) {
        List<PermisoResponse> lista = r.getPermisos().stream()
                .map(PermisoResponse::fromEntity)
                .sorted(Comparator.comparing(PermisoResponse::modulo).thenComparing(PermisoResponse::codigo))
                .toList();
        return new RolResponse(r.getId(), r.getNombre(), r.getDescripcion(), lista);
    }
}