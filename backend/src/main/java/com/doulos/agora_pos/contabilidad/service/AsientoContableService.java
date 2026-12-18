package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.CrearLineaAsientoRequest;
import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.repository.AsientoContableRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AsientoContableService {

    private static final Set<ConceptoContable> CONCEPTOS_SUBMAYOR = EnumSet.of(
            ConceptoContable.MERCADERIAS,
            ConceptoContable.DEUDORES,
            ConceptoContable.PROVEEDORES
    );

    private final CuentaAutomaticaService cuentaAutomaticaService;
    private final CuentaContableService cuentaContableService;
    private final CuentaFondoService cuentaFondoService;
    private final AsientoContableRepository asientoRepository;

    @Transactional
    public AsientoContableDetailResponse crearAsientoManual(CrearAsientoContableRequest dto, Usuario usuario) {
        Set<Long> cuentasBloqueadas = cuentaAutomaticaService.obtenerIdsCuentasDeSubmayor(CONCEPTOS_SUBMAYOR);
        List<PartidaContable> partidas = new ArrayList<>();

        for (CrearLineaAsientoRequest item : dto.lineas()) {
            CuentaContable cuenta = cuentaContableService.obtenerEntidadActivaEImputable(item.cuentaContableId());

            if (cuentasBloqueadas.contains(cuenta.getId())) {
                throw new IllegalStateException("La cuenta '" + cuenta.getNombre() + "' pertenece a un submayor y no admite asientos manuales");
            }

            PartidaContable partida = new PartidaContable(cuenta, item.debe(), item.haber());
            partidas.add(partida);
            cuentaFondoService.impactarSiEsFondo(cuenta.getId(), partida.debe(), partida.haber());
        }

        AsientoContable asiento = AsientoContable.crear(dto.descripcion(), usuario, TipoOrigenAsiento.MANUAL, null, partidas);
        return AsientoContableDetailResponse.fromEntity(asientoRepository.save(asiento));
    }

    // Registra asientos automáticos desde cualquier módulo sin acoplar contabilidad
    @Transactional(propagation = Propagation.MANDATORY)
    public AsientoContable registrarDesdeOrigen(Contabilizable origen, Usuario usuario) {
        List<PartidaContable> partidas = origen.generarPartidas(cuentaAutomaticaService::obtenerCuentaAutomaticaActiva);
        AsientoContable asiento = AsientoContable.crear(
                origen.descripcionAsiento(),
                usuario,
                origen.tipoOrigen(),
                origen.origenId(),
                partidas
        );
        return asientoRepository.save(asiento);
    }

    // Genera el contra-asiento de una compra o venta anulada (RN-CON-06)
    @Transactional(propagation = Propagation.MANDATORY)
    public AsientoContable revertirPorOrigen(TipoOrigenAsiento origen, Long origenId, Usuario usuario, String motivo) {
        AsientoContable original = switch (origen) {
            case COMPRA -> asientoRepository.findByCompraId(origenId)
                    .orElseThrow(() -> new EntityNotFoundException("No se encontró asiento para la compra #" + origenId));
            case VENTA -> asientoRepository.findByVentaId(origenId)
                    .orElseThrow(() -> new EntityNotFoundException("No se encontró asiento para la venta #" + origenId));
            default -> throw new IllegalArgumentException("El origen " + origen + " no admite reversa automática");
        };

        if (asientoRepository.existsByReversaAsientoId(original.getId())) {
            throw BusinessException.conflict("El asiento #" + original.getId() + " ya fue revertido");
        }

        AsientoContable reversa = original.crearReversa(usuario, motivo);
        return asientoRepository.save(reversa);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public AsientoContable revertirPorOrigen(
            TipoOrigenAsiento origen, Long origenId, Usuario usuario, String motivo,
            Map<Long, CuentaContable> sustituciones
    ) {
        AsientoContable original = switch (origen) {
            case COMPRA -> asientoRepository.findByCompraId(origenId)
                    .orElseThrow(() -> new EntityNotFoundException("No se encontró asiento para la compra #" + origenId));
            case VENTA -> asientoRepository.findByVentaId(origenId)
                    .orElseThrow(() -> new EntityNotFoundException("No se encontró asiento para la venta #" + origenId));
            default -> throw new IllegalArgumentException("El origen " + origen + " no admite reversa automática");
        };

        if (asientoRepository.existsByReversaAsientoId(original.getId())) {
            throw BusinessException.conflict("El asiento #" + original.getId() + " ya fue revertido");
        }

        AsientoContable reversa = original.crearReversa(usuario, motivo, sustituciones);
        return asientoRepository.save(reversa);
    }
}