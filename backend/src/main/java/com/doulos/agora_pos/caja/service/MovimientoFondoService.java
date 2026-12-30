package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.repository.MovimientoFondoRepository;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MovimientoFondoService {

    private final MovimientoFondoRepository movimientoFondoRepository;
    private final CajaService cajaService;
    private final SesionCajaService sesionCajaService;
    private final CuentaFondoService cuentaFondoService;
    private final CuentaContableService cuentaContableService;
    private final AsientoContableService asientoContableService;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public List<MovimientoFondoResponse> listar(
            LocalDate desde,
            LocalDate hasta,
            TipoMovimientoFondo tipo,
            Long cuentaFondoId,
            boolean incluirContrapartida
    ) {
        ZoneId zone = configuracionLocalService.obtenerZonaHoraria();
        LocalDate fechaHasta = (hasta != null) ? hasta : LocalDate.now(zone);
        LocalDate fechaDesde = (desde != null) ? desde : fechaHasta.minusDays(29);
        if (fechaDesde.isAfter(fechaHasta)) {
            throw BusinessException.unprocessable("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        OffsetDateTime desdeUtc = fechaDesde.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime hastaUtc = fechaHasta.plusDays(1).atStartOfDay(zone).minusNanos(1).toOffsetDateTime();

        return movimientoFondoRepository.buscarPorFiltros(desdeUtc, hastaUtc, tipo, cuentaFondoId).stream()
                .map(MovimientoFondoResponse::fromEntity)
                .map(res -> incluirContrapartida ? res : res.sinContrapartida())
                .toList();
    }

    @Transactional
    public MovimientoFondoResponse registrarMovimiento(MovimientoFondoRequest dto, Usuario usuario) {
        TipoMovimientoFondo tipo = dto.tipo();
        Long origenId = dto.cuentaFondoOrigenId();
        Long destinoId = dto.cuentaFondoDestinoId();

        boolean esGestorTesoreria = tienePermisoTesoreria(usuario);
        boolean incluirContrapartida = tienePermisoContabilidad(usuario);
        // APORTE, RETIRO e INGRESO son movimientos de tesorería exclusivos de gestión
        if (esTipoSoloTesoreria(tipo) && !esGestorTesoreria) {
            throw new AccessDeniedException("No tenés permisos para registrar movimientos de tipo " + tipo);
        }

        // RN-SEG-07: serializa reintentos concurrentes y valida alcance RBAC
        movimientoFondoRepository.adquirirLockIdempotencia("mov-fondo:" + dto.idempotencyKey());
        Optional<MovimientoFondo> existente = movimientoFondoRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            MovimientoFondo previo = existente.get();
            if ((esTipoSoloTesoreria(previo.getTipo()) || previo.getSesionCaja() == null) && !esGestorTesoreria) {
                throw new AccessDeniedException("No tenés permisos para consultar movimientos de tesorería");
            }
            MovimientoFondoResponse res = MovimientoFondoResponse.fromEntity(previo);
            return incluirContrapartida ? res : res.sinContrapartida();
        }

        // Válida extremos requeridos según el tipo antes de tocar la BD
        tipo.validarExtremos(origenId, destinoId, dto.cuentaContableContrapartidaId());

        // Exige y bloquea (FOR SHARE) la sesión de caja antes de bloquear fondos (orden global)
        SesionCaja sesionCaja = resolverSesionCajaSiAplica(origenId, destinoId);

        // Un cajero con cajas:operar solo puede mover fondos vinculados a una caja física abierta
        if (sesionCaja == null && !esGestorTesoreria) {
            throw new AccessDeniedException("No tenés permisos para operar fondos de tesorería fuera de una caja física");
        }

        BigDecimal monto = dto.monto().setScale(2, RoundingMode.HALF_UP);

        // Bloquea los fondos en orden ascendente de ID para evitar deadlocks
        CuentaFondo origen;
        CuentaFondo destino;
        if (origenId != null && destinoId != null && origenId > destinoId) {
            destino = cuentaFondoService.obtenerYBloquearActivo(destinoId);
            origen = cuentaFondoService.obtenerYBloquearActivo(origenId);
        } else {
            origen = (origenId != null) ? cuentaFondoService.obtenerYBloquearActivo(origenId) : null;
            destino = (destinoId != null) ? cuentaFondoService.obtenerYBloquearActivo(destinoId) : null;
        }

        // Busca la contrapartida solo si el tipo de movimiento la requiere
        CuentaContable contrapartida = tipo.requiereContrapartida()
                ? cuentaContableService.obtenerEntidadActivaEImputable(dto.cuentaContableContrapartidaId())
                : null;

        // Instancia la subclase concreta y válida reglas propias del dominio
        MovimientoFondo movimiento = tipo.crear(
                dto.idempotencyKey(), origen, destino, contrapartida, sesionCaja, usuario, monto, dto.motivo()
        );

        // Impacta los saldos de los fondos administrados por Hibernate
        movimiento.aplicarSaldos();

        movimiento = movimientoFondoRepository.save(movimiento);

        // Genera el asiento contable de forma polimórfica
        asientoContableService.registrarDesdeOrigen(movimiento, usuario);

        MovimientoFondoResponse response = MovimientoFondoResponse.fromEntity(movimiento);
        return incluirContrapartida ? response : response.sinContrapartida();
    }

    private SesionCaja resolverSesionCajaSiAplica(Long origenId, Long destinoId) {
        SesionCaja sesionOrigen = obtenerSesionAbiertaSiEsCaja(origenId);
        SesionCaja sesionDestino = obtenerSesionAbiertaSiEsCaja(destinoId);

        // La tabla tiene una sola columna sesion_caja_id
        if (sesionOrigen != null && sesionDestino != null) {
            throw BusinessException.conflict(
                    "No se permite transferir directo entre dos cajas físicas; pase el efectivo por Caja Fuerte"
            );
        }
        return (sesionOrigen != null) ? sesionOrigen : sesionDestino;
    }

    private SesionCaja obtenerSesionAbiertaSiEsCaja(Long fondoId) {
        if (fondoId == null) {
            return null;
        }
        return cajaService.buscarPorCuentaFondoId(fondoId)
                .map(sesionCajaService::exigirSesionAbiertaPorCaja)
                .orElse(null);
    }

    private boolean esTipoSoloTesoreria(TipoMovimientoFondo tipo) {
        return tipo == TipoMovimientoFondo.APORTE
                || tipo == TipoMovimientoFondo.RETIRO
                || tipo == TipoMovimientoFondo.INGRESO;
    }

    private boolean tienePermisoTesoreria(Usuario usuario) {
        return usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "cajas:gestionar".equals(auth) || "contabilidad:gestionar".equals(auth));
    }

    private boolean tienePermisoContabilidad(Usuario usuario) {
        return usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("contabilidad:gestionar"::equals);
    }
}