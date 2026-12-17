package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.repository.MovimientoFondoRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class MovimientoFondoService {

    private final MovimientoFondoRepository movimientoFondoRepository;
    private final CajaService cajaService;
    private final SesionCajaService sesionCajaService;
    private final CuentaFondoService cuentaFondoService;
    private final CuentaContableService cuentaContableService;
    private final AsientoContableService asientoContableService;

    @Transactional
    public MovimientoFondoResponse registrarMovimiento(MovimientoFondoRequest dto, Usuario usuario) {
        // Paso 4: devuelve el registro original si la clave ya se procesó
        Optional<MovimientoFondo> existente = movimientoFondoRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return MovimientoFondoResponse.fromEntity(existente.get());
        }

        // Variables Locales:
        TipoMovimientoFondo tipo = dto.tipo();
        Long origenId = dto.cuentaFondoOrigenId();
        Long destinoId = dto.cuentaFondoDestinoId();
        CuentaFondo origen;
        CuentaFondo destino;

        // Paso 5: válida combinación de extremos según el tipo
        tipo.validarExtremos(
                dto.cuentaFondoOrigenId(),
                dto.cuentaFondoDestinoId(),
                dto.cuentaContableContrapartidaId()
        );

        BigDecimal monto = dto.monto().setScale(2, RoundingMode.HALF_UP);

        // Si hay ambos extremos, bloquea primero el ID menor para evitar deadlocks
        if (origenId != null && destinoId != null && origenId > destinoId) {
            destino = cuentaFondoService.obtenerYBloquearActivo(destinoId);
            origen = cuentaFondoService.obtenerYBloquearActivo(origenId);
        } else {
            origen = (origenId != null) ? cuentaFondoService.obtenerYBloquearActivo(origenId) : null;
            destino = (destinoId != null) ? cuentaFondoService.obtenerYBloquearActivo(destinoId) : null;
        }

        // Reúsa validación de cuenta activa e imputable y controla tipo
        CuentaContable contrapartida = null;
        if (tipo.requiereContrapartida()) {
            contrapartida = cuentaContableService.obtenerEntidadActivaEImputable(dto.cuentaContableContrapartidaId());
            tipo.validarTipoContrapartida(contrapartida.getTipo());
        }

        // Paso 5b: exige sesión abierta si algún extremo es caja física
        SesionCaja sesionCaja = resolverSesionCajaSiAplica(origen, destino);

        // Pasos 6 y 7: válida efectivo disponible y actualiza saldos vía servicio
        if (origen != null) {
            cuentaFondoService.debitar(origen, monto);
        }
        if (destino != null) {
            cuentaFondoService.acreditar(destino, monto);
        }

        MovimientoFondo movimiento = MovimientoFondo.builder()
                .idempotencyKey(dto.idempotencyKey())
                .tipo(tipo)
                .cuentaFondoOrigen(origen)
                .cuentaFondoDestino(destino)
                .cuentaContableContrapartida(contrapartida)
                .sesionCaja(sesionCaja)
                .usuario(usuario)
                .monto(monto)
                .motivo(dto.motivo())
                .build();

        movimiento = movimientoFondoRepository.save(movimiento);

        // Registra el asiento contable desde el servicio dueño
        asientoContableService.registrarAsientoMovimientoFondo(movimiento, usuario);

        return MovimientoFondoResponse.fromEntity(movimiento);
    }


    private SesionCaja resolverSesionCajaSiAplica(CuentaFondo origen, CuentaFondo destino) {
        SesionCaja sesionOrigen = obtenerSesionAbiertaSiEsCaja(origen);
        SesionCaja sesionDestino = obtenerSesionAbiertaSiEsCaja(destino);

        // La tabla tiene una sola columna sesion_caja_id
        if (sesionOrigen != null && sesionDestino != null) {
            throw new IllegalStateException(
                    "No se permite transferir directo entre dos cajas físicas; pase el efectivo por Caja Fuerte"
            );
        }
        return (sesionOrigen != null) ? sesionOrigen : sesionDestino;
    }

    private SesionCaja obtenerSesionAbiertaSiEsCaja(CuentaFondo fondo) {
        if (fondo == null) {
            return null;
        }
        return cajaService.buscarPorCuentaFondoId(fondo.getId())
                .map(sesionCajaService::exigirSesionAbiertaPorCaja)
                .orElse(null);
    }
}