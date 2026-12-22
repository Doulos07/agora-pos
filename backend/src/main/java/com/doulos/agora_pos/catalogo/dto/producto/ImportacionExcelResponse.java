package com.doulos.agora_pos.catalogo.dto.producto;

import java.util.List;

public record ImportacionExcelResponse(
        boolean valido,
        boolean soloValidar,
        int productosACrear,
        int productosAActualizar,
        int cambiosPrecio,
        int ajustesStock,
        List<ErrorFilaExcel> errores
) {}