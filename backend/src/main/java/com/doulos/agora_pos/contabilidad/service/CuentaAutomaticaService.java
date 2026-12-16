package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CuentaAutomaticaService {

    private final CuentaAutomaticaRepository cuentaAutomaticaRepository;
    private final CuentaContableRepository cuentaContableRepository;

    @Transactional(readOnly = true)
    public List<CuentaAutomatica> listarTodas() {
        return cuentaAutomaticaRepository.findAll();
    }

    @Transactional
    public CuentaAutomatica asignarCuenta(ConceptoContable concepto, Long cuentaContableId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaContableId)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta contable no encontrada: " + cuentaContableId));

        // RN-CON-07: debe ser imputable y activa
        if (!cuenta.isActivo() || !cuenta.isImputable()) {
            throw new IllegalStateException("La cuenta contable debe estar activa y ser imputable");
        }

        CuentaAutomatica config = cuentaAutomaticaRepository.findByConcepto(concepto)
                .orElseGet(() -> {
                    CuentaAutomatica nueva = new CuentaAutomatica();
                    nueva.setConcepto(concepto);
                    return nueva;
                });

        config.setCuentaContable(cuenta);
        return cuentaAutomaticaRepository.save(config);
    }

    @Transactional(readOnly = true)
    public CuentaContable obtenerCuentaAutomaticaActiva(ConceptoContable concepto) {
        CuentaAutomatica config = cuentaAutomaticaRepository.findByConcepto(concepto)
                .orElseThrow(() -> new IllegalStateException("Falta configurar cuenta automática: " + concepto));

        CuentaContable cuenta = config.getCuentaContable();
        if (!cuenta.isActivo() || !cuenta.isImputable()) {
            throw new IllegalStateException("La cuenta automática '" + concepto + "' está inactiva o no es imputable");
        }
        return cuenta;
    }

    public Set<Long> obtenerIdsCuentasDeSubmayor(Set<ConceptoContable> CONCEPTOS_SUBMAYOR) {
        return cuentaAutomaticaRepository.findByConceptoIn(CONCEPTOS_SUBMAYOR).stream()
                .map(ca -> ca.getCuentaContable().getId())
                .collect(java.util.stream.Collectors.toSet());
    }
}