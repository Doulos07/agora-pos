package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoCrearDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoResponseDTO;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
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
        return cuentaFondoRepository.findAll()
                .stream().map(CuentaFondoResponseDTO::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public CuentaFondoResponseDTO obtenerCuentaId (Long id){
        return CuentaFondoResponseDTO.fromEntity(obtenerCuenta(id));
    }

    @Transactional
    public CuentaFondoResponseDTO crearCuenta (CuentaFondoCrearDTO dto){
        if (cuentaFondoRepository.existsByNombre(dto.nombre())) throw new IllegalArgumentException("Ya existe una cuenta de fondo con nombre '" + dto.nombre() + "'");

        CuentaContable cuentaContable = cuentaContableService.obtenerEntidadActivaEImputable(dto.cuentaContableId());
        if (cuentaContable == null) throw new EntityNotFoundException("Cuenta contable no encontrada");

        CuentaFondo cuentaFondo = CuentaFondo.builder()
                .nombre(dto.nombre())
                .cuentaContable(cuentaContable)
                .tipo(dto.tipo())
                .build();

        return CuentaFondoResponseDTO.fromEntity(cuentaFondoRepository.save(cuentaFondo));
    }

    @Transactional(readOnly = true)
    public CuentaFondo obtenerFondoEfectivoActivo(Long id) {
        CuentaFondo fondo = cuentaFondoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta de fondo no encontrada con id: " + id));

        if (!fondo.isActivo()) {
            throw new IllegalStateException("La cuenta de fondo seleccionada está inactiva");
        }

        if (fondo.getTipo() != TipoCuentaFondo.EFECTIVO) {
            throw new IllegalStateException("Una caja física solo puede vincularse a una cuenta de fondo de tipo EFECTIVO");
        }

        return fondo;
    }

    public CuentaFondo obtenerCuenta(Long id) {
        return  cuentaFondoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta Fondo no encontrado"));
    }

    @Transactional
    public void impactarSiEsFondo(Long cuentaContableId, BigDecimal debe, BigDecimal haber) {
        // Solo impacta si la cuenta contable está vinculada a un fondo
        cuentaFondoRepository.findByCuentaContableId(cuentaContableId).ifPresent(fondo -> {
            if (!fondo.isActivo()) {
                throw new IllegalStateException("La cuenta de fondo '" + fondo.getNombre() + "' está inactiva");
            }

            BigDecimal nuevoSaldo = fondo.getSaldoActual().add(debe).subtract(haber);

            if (fondo.getTipo() == TipoCuentaFondo.EFECTIVO && nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException("Saldo insuficiente en efectivo en '" + fondo.getNombre() + "'");
            }

            fondo.setSaldoActual(nuevoSaldo);
        });
    }

    // CuentaFondoService: bloqueo, validación y actualización de saldos
    @Transactional(propagation = Propagation.MANDATORY)
    public CuentaFondo obtenerYBloquearActivo(Long id) {
        CuentaFondo fondo = cuentaFondoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta de fondo no encontrada: " + id));
        if (!fondo.isActivo()) {
            throw new IllegalStateException("La cuenta de fondo no está activa: " + fondo.getNombre());
        }
        CuentaContable cuentaContable = fondo.getCuentaContable();
        if (!cuentaContable.isActivo() || !cuentaContable.isImputable()) {
            throw new IllegalStateException("La cuenta contable del fondo no está activa o no es imputable");
        }
        return fondo;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void debitar(CuentaFondo fondo, BigDecimal monto) {
        if (fondo.getTipo() == TipoCuentaFondo.EFECTIVO
                && fondo.getSaldoActual().compareTo(monto) < 0) {
            throw new IllegalStateException(
                    "Saldo insuficiente en '" + fondo.getNombre() + "'. Disponible: " + fondo.getSaldoActual()
            );
        }
        fondo.setSaldoActual(fondo.getSaldoActual().subtract(monto));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void acreditar(CuentaFondo fondo, BigDecimal monto) {
        fondo.setSaldoActual(fondo.getSaldoActual().add(monto));
    }
}