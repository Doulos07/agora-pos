package com.doulos.agora_pos.catalogo.dto.rubro;

import com.doulos.agora_pos.catalogo.entity.Rubro;

public record RubroResponse(Long id, String nombre, boolean activo) {
    public static RubroResponse fromEntity(Rubro r) {
        return new RubroResponse(r.getId(), r.getNombre(), r.isActivo());
    }
}