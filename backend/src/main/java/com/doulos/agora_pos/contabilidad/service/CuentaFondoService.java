package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.domain.ValidadorBajaCuentaFondo;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoActualizarRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.repository.LineaAsientoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CuentaFondoService {

    private final CuentaFondoRepository cuentaFondoRepository;
    private final CuentaContableService cuentaContableService;
    private final LineaAsientoRepository lineaAsientoRepository;
    private final List<ValidadorBajaCuentaFondo> validadoresBaja;

    @Transactional(readOnly = true)
    public List<CuentaFondoResponse> obtenerListaCuentaFondo() {
        return cuentaFondoRepository.findAll().stream()
                .map(CuentaFondoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CuentaFondoResponse obtenerCuentaId(Long id) {
        return CuentaFondoResponse.fromEntity(obtenerCuenta(id));
    }

    @Transactional
    public CuentaFondoResponse crearCuenta(CrearCuentaFondoRequest dto) {
        String nombre = dto.nombre().trim();
        if (cuentaFondoRepository.existsByNombreIgnoreCase(nombre)) {
            throw BusinessException.conflict("Ya existe una cuenta de fondo con nombre '" + nombre + "'");
        }
        // RN-CON-08: relación 1 a 1 con cuenta contable de ACTIVO
        if (cuentaFondoRepository.existsByCuentaContableId(dto.cuentaContableId())) {
            throw BusinessException.conflict("La cuenta contable ya está vinculada a otra cuenta de fondo");
        }
        // RN-CON-10: una cuenta con asientos previos descalzaría saldo_actual = 0
        if (lineaAsientoRepository.existsByCuentaContableId(dto.cuentaContableId())) {
            throw BusinessException.conflict("La cuenta contable ya tiene movimientos registrados y no puede vincularse a un fondo nuevo");
        }

        CuentaContable cuentaContable = cuentaContableService.obtenerEntidadActivaEImputable(dto.cuentaContableId());
        cuentaContable.validarTipo(TipoCuentaContable.ACTIVO);

        CuentaFondo cuentaFondo = CuentaFondo.builder()
                .nombre(nombre)
                .cuentaContable(cuentaContable)
                .tipo(dto.tipo())
                .build();

        return CuentaFondoResponse.fromEntity(cuentaFondoRepository.save(cuentaFondo));
    }

    @Transactional(readOnly = true)
    public List<CuentaFondoResponse> obtenerListaCuentaFondo(boolean soloActivos) {
        List<CuentaFondo> lista = soloActivos
                ? cuentaFondoRepository.findByActivoTrueOrderByNombreAsc()
                : cuentaFondoRepository.findAllByOrderByNombreAsc();
        return lista.stream()
                .map(CuentaFondoResponse::fromEntity)
                .toList();
    }

    @Transactional
    public CuentaFondoResponse editarCuenta(Long id, CuentaFondoActualizarRequest dto) {
        CuentaFondo fondo = obtenerCuenta(id);
        String nombre = dto.nombre().trim();
        if (cuentaFondoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw BusinessException.conflict("Ya existe otra cuenta de fondo con nombre '" + nombre + "'");
        }
        fondo.actualizarNombre(nombre);
        return CuentaFondoResponse.fromEntity(fondo);
    }

    @Transactional
    public void activarCuenta(Long id) {
        obtenerCuenta(id).activar();
    }

    @Transactional
    public void desactivarCuenta(Long id) {
        // Bloquea la fila para evitar movimientos concurrentes mientras valida saldo == 0
        CuentaFondo fondo = cuentaFondoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta de fondo no encontrada con id: " + id));
        if (!fondo.isActivo()) {
            return;
        }
        for (ValidadorBajaCuentaFondo validador : validadoresBaja) {
            validador.validarDesactivacion(id);
        }
        fondo.desactivar();
    }

    @Transactional(readOnly = true)
    public CuentaFondo obtenerFondoEfectivoActivo(Long id) {
        CuentaFondo fondo = obtenerCuenta(id);
        fondo.validarOperable();

        if (fondo.getTipo() != TipoCuentaFondo.EFECTIVO) {
            throw BusinessException.unprocessable("Una caja física solo puede vincularse a una cuenta de fondo de tipo EFECTIVO");
        }
        return fondo;
    }

    public CuentaFondo obtenerCuenta(Long id) {
        return cuentaFondoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta de fondo no encontrada con id: " + id));
    }

    // Bloquea e impacta fondos en orden ascendente de ID para evitar deadlocks
    @Transactional(propagation = Propagation.MANDATORY)
    public void impactarSiSonFondos(Map<Long, BigDecimal> netoPorCuentaContable) {
        if (netoPorCuentaContable == null || netoPorCuentaContable.isEmpty()) {
            return;
        }
        List<CuentaFondoRepository.FondoContableProjection> fondos =
                cuentaFondoRepository.findIdsPorCuentaContableIdsOrdenados(netoPorCuentaContable.keySet());

        for (CuentaFondoRepository.FondoContableProjection ref : fondos) {
            CuentaFondo fondo = obtenerYBloquearActivo(ref.getId());
            BigDecimal neto = netoPorCuentaContable.getOrDefault(ref.getCuentaContableId(), BigDecimal.ZERO);
            BigDecimal debe = neto.compareTo(BigDecimal.ZERO) > 0 ? neto : BigDecimal.ZERO;
            BigDecimal haber = neto.compareTo(BigDecimal.ZERO) < 0 ? neto.abs() : BigDecimal.ZERO;
            fondo.impactar(debe, haber);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public CuentaFondo obtenerYBloquearActivo(Long id) {
        CuentaFondo fondo = cuentaFondoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta de fondo no encontrada: " + id));
        fondo.validarOperable();
        return fondo;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void debitar(CuentaFondo fondo, BigDecimal monto) {
        fondo.debitar(monto);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void acreditar(CuentaFondo fondo, BigDecimal monto) {
        fondo.acreditar(monto);
    }
}