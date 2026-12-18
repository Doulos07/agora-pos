package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoCrearDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponseDTO;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CuentaFondoService {

    private final CuentaFondoRepository cuentaFondoRepository;
    private final CuentaContableService cuentaContableService;

    @Transactional(readOnly = true)
    public List<CuentaFondoResponseDTO> obtenerListaCuentaFondo() {
        return cuentaFondoRepository.findAll().stream()
                .map(CuentaFondoResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CuentaFondoResponseDTO obtenerCuentaId(Long id) {
        return CuentaFondoResponseDTO.fromEntity(obtenerCuenta(id));
    }

    @Transactional
    public CuentaFondoResponseDTO crearCuenta(CuentaFondoCrearDTO dto) {
        if (cuentaFondoRepository.existsByNombre(dto.nombre())) {
            throw BusinessException.conflict("Ya existe una cuenta de fondo con nombre '" + dto.nombre() + "'");
        }
        // RN-CON-08: relación 1 a 1 con cuenta contable de ACTIVO
        if (cuentaFondoRepository.existsByCuentaContableId(dto.cuentaContableId())) {
            throw BusinessException.conflict("La cuenta contable ya está vinculada a otra cuenta de fondo");
        }

        CuentaContable cuentaContable = cuentaContableService.obtenerEntidadActivaEImputable(dto.cuentaContableId());
        cuentaContable.validarTipo(TipoCuentaContable.ACTIVO);

        CuentaFondo cuentaFondo = CuentaFondo.builder()
                .nombre(dto.nombre().trim())
                .cuentaContable(cuentaContable)
                .tipo(dto.tipo())
                .build();

        return CuentaFondoResponseDTO.fromEntity(cuentaFondoRepository.save(cuentaFondo));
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

    @Transactional
    public void impactarSiEsFondo(Long cuentaContableId, BigDecimal debe, BigDecimal haber) {
        cuentaFondoRepository.findByCuentaContableId(cuentaContableId)
                .ifPresent(fondo -> fondo.impactar(debe, haber));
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