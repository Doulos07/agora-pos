package com.doulos.agora_pos.catalogo.dto.categoria;

import com.doulos.agora_pos.catalogo.entity.Categoria;

public record CategoriaResponse(Long id, String nombre, boolean activo) {
    public static CategoriaResponse fromEntity(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNombre(), c.isActivo());
    }
}