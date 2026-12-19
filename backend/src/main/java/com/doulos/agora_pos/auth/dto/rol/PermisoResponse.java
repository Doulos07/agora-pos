// PermisoResponse.java
package com.doulos.agora_pos.auth.dto.rol;

import com.doulos.agora_pos.auth.entity.Permiso;

public record PermisoResponse(
        Long id,
        String codigo,
        String modulo,
        String descripcion
) {
    public static PermisoResponse fromEntity(Permiso p) {
        return new PermisoResponse(p.getId(), p.getCodigo(), p.getModulo(), p.getDescripcion());
    }
}