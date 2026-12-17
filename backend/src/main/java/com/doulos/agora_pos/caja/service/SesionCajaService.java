package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.UsuarioService;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.repository.SesionCajaRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class SesionCajaService {

    private final SesionCajaRepository sesionCajaRepository;
    private final CajaService cajaService;
    private final UsuarioService usuarioService;


    @Transactional
    public SesionCajaOperativaResponse abrirSesion(CrearSesionCajaRequest dto, Usuario usuarioApertura) {
        Caja caja = cajaService.obtenerCajaActiva(dto.cajaId());

        // RN-CAJ-01: impide abrir si ya existe una sesión abierta
        if (sesionCajaRepository.existsByCajaIdAndEstado(caja.getId(), EstadoCaja.ABIERTA)) {
            throw new IllegalStateException("La caja '" + caja.getNombre() + "' ya tiene una sesión abierta");
        }

        // RN-CAJ-08: exige coincidencia exacta con el saldo actual del fondo
        BigDecimal saldoFondo = caja.getCuentaFondo().getSaldoActual();
        if (dto.montoInicial().compareTo(saldoFondo) != 0) {
            BigDecimal diferencia = dto.montoInicial().subtract(saldoFondo);
            throw new IllegalStateException(
                    String.format("El monto inicial ($%s) no coincide con el saldo del fondo ($%s). Diferencia: $%s",
                            dto.montoInicial(), saldoFondo, diferencia)
            );
        }

        SesionCaja nuevaSesion = SesionCaja.builder()
                .caja(caja)
                .usuarioApertura(usuarioApertura)
                .montoInicial(dto.montoInicial())
                .estado(EstadoCaja.ABIERTA)
                .build();

        SesionCaja guardada = sesionCajaRepository.save(nuevaSesion);
        return SesionCajaOperativaResponse.fromEntity(guardada);
    }


    @Transactional
    public SesionCajaOperativaResponse cerrarSesion(Long sesionId, CerrarSesionCajaRequest dto, Usuario usuarioCierre) {
        SesionCaja sesion = buscarSesionActiva(sesionId);

        if (sesion.getEstado() != EstadoCaja.ABIERTA) {
            throw new IllegalStateException("La sesión de caja ya se encuentra cerrada");
        }

        CuentaFondo fondo = sesion.getCaja().getCuentaFondo();
        BigDecimal efectivoEsperado = fondo.getSaldoActual();
        BigDecimal efectivoDeclarado = dto.efectivoDeclarado().setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferencia = efectivoDeclarado.subtract(efectivoEsperado);

        sesion.setUsuarioCierre(usuarioCierre);
        sesion.setEfectivoEsperado(efectivoEsperado);
        sesion.setEfectivoDeclarado(efectivoDeclarado);
        sesion.setEstado(EstadoCaja.CERRADA);
        sesion.setFechaCierre(OffsetDateTime.now(ZoneOffset.UTC));

        if (diferencia.compareTo(BigDecimal.ZERO) != 0) {
            throw new  IllegalStateException("existe diferencia entre Caja (" + efectivoDeclarado + ") y Cuenta fondo (" + efectivoEsperado + ")");
            // Aquí va el asiento contable con DIFERENCIA_CAJA y el ajuste de saldo
        }

        SesionCaja cerrada = sesionCajaRepository.save(sesion);
        return SesionCajaOperativaResponse.fromEntity(cerrada);
    }


    @Transactional(readOnly = true)
    public SesionCajaOperativaResponse buscarSesionActivaPorUsuario (Usuario usuarioApertura) {
        SesionCaja sesionCaja = sesionCajaRepository.findSesionAbiertaPorUsuario(usuarioApertura.getId())
                .orElseThrow(() -> new EntityNotFoundException("El Usuario no cuenta con sesión de caja"));

        return SesionCajaOperativaResponse.fromEntity(sesionCaja);
    }


    @Transactional(readOnly = true)
    public SesionCajaAdminResponse buscarDetalleAdmin (Long sesionId) {
        SesionCaja sesionCaja = buscarSesionDetalle(sesionId);
        return SesionCajaAdminResponse.fromEntity(sesionCaja);
    }


    @Transactional(readOnly = true)
    public SesionCaja exigirSesionAbiertaPorCaja(Caja caja) {
        return sesionCajaRepository.findByCajaIdAndEstado(caja.getId(), EstadoCaja.ABIERTA)
                .orElseThrow(() -> new IllegalStateException(
                        "La caja '" + caja.getNombre() + "' debe tener una sesión ABIERTA"));
    }

    // HELPER PRIVADO

    private SesionCaja buscarSesionActiva(Long sesionId) {
        return sesionCajaRepository.findByCajaIdAndEstado(sesionId, EstadoCaja.ABIERTA).orElseThrow(
                () -> new EntityNotFoundException("La sesión no existe")
        );
    }

    private SesionCaja buscarSesionDetalle(Long sesionId) {
        return sesionCajaRepository.findById(sesionId).orElseThrow(
                () -> new EntityNotFoundException("La sesión no existe"));
    }


}