package com.doulos.agora_pos.catalogo.dto.producto;

public record ErrorFilaExcel(
        int fila,
        String columna,
        String mensaje
) {}