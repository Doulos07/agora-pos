package com.doulos.agora_pos.caja.dto.sesionCaja;

import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SesionCajaAdminResponse(
        Long id,
        Long cajaId,
        String cajaNombre,
        String usuarioApertura,
        String usuarioCierre,
        BigDecimal montoInicial,
        BigDecimal efectivoEsperado,
        BigDecimal efectivoDeclarado,
        BigDecimal diferencia,
        EstadoCaja estado,
        OffsetDateTime fechaApertura,
        OffsetDateTime fechaCierre
) {
    public static SesionCajaAdminResponse fromEntity(SesionCaja sesion) {
        // Calcula diferencia solo cuando la sesión ya está cerrada
        BigDecimal diferencia = null;
        if (sesion.getEfectivoDeclarado() != null && sesion.getEfectivoEsperado() != null) {
            diferencia = sesion.getEfectivoDeclarado().subtract(sesion.getEfectivoEsperado());
        }

        String nombreCierre = (sesion.getUsuarioCierre() != null)
                ? sesion.getUsuarioCierre().getNombreCompleto()
                : null;

        return new SesionCajaAdminResponse(
                sesion.getId(),
                sesion.getCaja().getId(),
                sesion.getCaja().getNombre(),
                sesion.getUsuarioApertura().getNombreCompleto(),
                nombreCierre,
                sesion.getMontoInicial(),
                sesion.getEfectivoEsperado(),
                sesion.getEfectivoDeclarado(),
                diferencia,
                sesion.getEstado(),
                sesion.getFechaApertura(),
                sesion.getFechaCierre()
        );
    }
}