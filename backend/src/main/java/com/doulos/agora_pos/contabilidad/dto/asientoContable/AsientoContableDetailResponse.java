package com.doulos.agora_pos.contabilidad.dto.asientoContable;

import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.LineaAsientoResponse;
import com.doulos.agora_pos.contabilidad.entity.AsientoContable;

import java.time.OffsetDateTime;
import java.util.List;

public record AsientoContableDetailResponse(
    Long id,
    String descripcion,
    OffsetDateTime fecha,
    String usuarioNombre,
    List<LineaAsientoResponse> lineas
) {
    public static AsientoContableDetailResponse fromEntity(AsientoContable asiento) {
        List<LineaAsientoResponse> detalle = asiento.getLineas().stream()
                .map(LineaAsientoResponse::fromEntity)
                .toList();

        return new AsientoContableDetailResponse(
                asiento.getId(),
                asiento.getDescripcion(),
                asiento.getFecha(),
                asiento.getUsuario().getNombreCompleto(),
                detalle
        );
    }
}


