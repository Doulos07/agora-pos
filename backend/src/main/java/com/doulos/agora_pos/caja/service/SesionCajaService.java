package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.repository.SesionCajaRepository;
import com.doulos.agora_pos.caja.specification.SesionCajaSpecs;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SesionCajaService {

    private final SesionCajaRepository sesionCajaRepository;
    private final CajaService cajaService;
    private final CuentaFondoService cuentaFondoService;
    private final AsientoContableService asientoContableService;
    private final ConfiguracionLocalService  configuracionLocalService;

    @Transactional
    public SesionCajaOperativaResponse abrirSesion(CrearSesionCajaRequest dto, Usuario usuarioApertura) {
        Caja caja = cajaService.obtenerCajaParaApertura(dto.cajaId());

        // RN-CAJ-01: impide abrir si ya existe una sesión abierta en esta caja o del mismo usuario
        if (sesionCajaRepository.existsByCajaIdAndEstado(caja.getId(), EstadoCaja.ABIERTA)) {
            throw BusinessException.conflict("La caja '" + caja.getNombre() + "' ya tiene una sesión abierta");
        }
        if (sesionCajaRepository.existsByUsuarioAperturaIdAndEstado(usuarioApertura.getId(), EstadoCaja.ABIERTA)) {
            throw BusinessException.conflict("Ya tenés una sesión de caja abierta");
        }

        // RN-CAJ-08: exige coincidencia exacta con el saldo bloqueado sin filtrar saldo ni diferencia (RN-CAJ-03)
        BigDecimal saldoFondo = caja.getCuentaFondo().getSaldoActual();
        if (dto.montoInicial().compareTo(saldoFondo) != 0) {
            throw BusinessException.unprocessable(
                    "El monto inicial declarado no coincide con el saldo registrado en el fondo de la caja. "
                            + "Verificá el conteo con un supervisor o registrá el ajuste correspondiente."
            );
        }

        SesionCaja nuevaSesion = SesionCaja.builder()
                .caja(caja)
                .usuarioApertura(usuarioApertura)
                .montoInicial(dto.montoInicial())
                .estado(EstadoCaja.ABIERTA)
                .build();

        return SesionCajaOperativaResponse.fromEntity(sesionCajaRepository.save(nuevaSesion));
    }

    @Transactional
    public SesionCajaOperativaResponse cerrarSesion(Long sesionId, CerrarSesionCajaRequest dto, Usuario usuarioCierre) {
        // Bloquea la sesión (FOR UPDATE) antes del fondo para serializar con operaciones activas
        SesionCaja sesion = sesionCajaRepository.findByIdForUpdate(sesionId)
                .orElseThrow(() -> new EntityNotFoundException("La sesión de caja no existe: " + sesionId));

        CuentaFondo fondo = cuentaFondoService.obtenerYBloquearActivo(sesion.getCaja().getCuentaFondo().getId());
        BigDecimal diferencia = sesion.cerrar(usuarioCierre, fondo.getSaldoActual(), dto.efectivoDeclarado());

        SesionCaja cerrada = sesionCajaRepository.save(sesion);

        // RN-CAJ-03: ajusta el fondo y registra asiento contable si hay diferencia
        if (diferencia.compareTo(BigDecimal.ZERO) > 0) {
            cuentaFondoService.acreditar(fondo, diferencia);
            asientoContableService.registrarDesdeOrigen(cerrada, usuarioCierre);
        } else if (diferencia.compareTo(BigDecimal.ZERO) < 0) {
            cuentaFondoService.debitar(fondo, diferencia.abs());
            asientoContableService.registrarDesdeOrigen(cerrada, usuarioCierre);
        }

        return SesionCajaOperativaResponse.fromEntity(cerrada);
    }

    @Transactional(readOnly = true)
    public SesionCajaOperativaResponse buscarSesionActivaPorUsuario(Usuario usuarioApertura) {
        SesionCaja sesionCaja = sesionCajaRepository.findSesionAbiertaPorUsuario(usuarioApertura.getId())
                .orElseThrow(() -> new EntityNotFoundException("El usuario no cuenta con sesión de caja abierta"));
        return SesionCajaOperativaResponse.fromEntity(sesionCaja);
    }

    @Transactional(readOnly = true)
    public List<SesionCajaOperativaResponse> listarSesionesAbiertasOperativas() {
        return sesionCajaRepository.findByEstadoOrderByFechaAperturaAsc(EstadoCaja.ABIERTA).stream()
                .map(SesionCajaOperativaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SesionCajaAdminResponse> listarHistorialAdmin(
            Long cajaId, EstadoCaja estado, LocalDate desde, LocalDate hasta
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw BusinessException.unprocessable("La fecha 'desde' no puede ser posterior a 'hasta'");
        }

        OffsetDateTime inicio = null;
        OffsetDateTime finExclusivo = null;
        if (desde != null || hasta != null) {
            ZoneId zona = configuracionLocalService.obtenerZonaHoraria();
            if (desde != null) inicio = desde.atStartOfDay(zona).toOffsetDateTime();
            if (hasta != null) finExclusivo = hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
        }

        Specification<SesionCaja> spec = SesionCajaSpecs.porCaja(cajaId)
                .and(SesionCajaSpecs.porEstado(estado))
                .and(SesionCajaSpecs.abiertaDesde(inicio))
                .and(SesionCajaSpecs.abiertaAntesDe(finExclusivo));

        Sort orden = Sort.by(Sort.Order.desc("fechaApertura"), Sort.Order.desc("id"));
        return sesionCajaRepository.findAll(spec, orden).stream()
                .map(SesionCajaAdminResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public SesionCajaAdminResponse buscarDetalleAdmin(Long sesionId) {
        return SesionCajaAdminResponse.fromEntity(buscarSesionDetalle(sesionId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public SesionCaja exigirSesionAbiertaPorCaja(Caja caja) {
        return sesionCajaRepository.findByCajaIdAndEstadoForShare(caja.getId(), EstadoCaja.ABIERTA)
                .orElseThrow(() -> BusinessException.conflict(
                        "La caja '" + caja.getNombre() + "' debe tener una sesión ABIERTA"
                ));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public SesionCaja exigirSesionAbierta(Long sesionId) {
        SesionCaja sesion = sesionCajaRepository.findByIdForShare(sesionId)
                .orElseThrow(() -> new EntityNotFoundException("La sesión de caja no existe: " + sesionId));
        if (sesion.getEstado() != EstadoCaja.ABIERTA) {
            throw BusinessException.conflict("La sesión de caja #" + sesionId + " no está ABIERTA");
        }
        return sesion;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<SesionCaja> buscarSesionAbiertaPorCaja(Caja caja) {
        return sesionCajaRepository.findByCajaIdAndEstadoForShare(caja.getId(), EstadoCaja.ABIERTA);
    }

    private SesionCaja buscarSesionDetalle(Long sesionId) {
        return sesionCajaRepository.findById(sesionId)
                .orElseThrow(() -> new EntityNotFoundException("La sesión de caja no existe: " + sesionId));
    }
}