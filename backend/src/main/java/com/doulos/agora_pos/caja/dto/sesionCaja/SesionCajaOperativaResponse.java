package com.doulos.agora_pos.caja.dto.sesionCaja;

import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SesionCajaOperativaResponse(
        Long id,
        Long cajaId,
        String cajaNombre,
        String usuarioApertura,
        BigDecimal montoInicial,
        BigDecimal efectivoDeclarado,
        EstadoCaja estado,
        OffsetDateTime fechaApertura,
        OffsetDateTime fechaCierre
) {
    public static SesionCajaOperativaResponse fromEntity(SesionCaja sesion) {
        // Oculta efectivoEsperado y diferencia para mantener arqueo ciego
        return new SesionCajaOperativaResponse(
                sesion.getId(),
                sesion.getCaja().getId(),
                sesion.getCaja().getNombre(),
                sesion.getUsuarioApertura().getNombreCompleto(),
                sesion.getMontoInicial(),
                sesion.getEfectivoDeclarado(),
                sesion.getEstado(),
                sesion.getFechaApertura(),
                sesion.getFechaCierre()
        );
    }
}