package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CuentaAutomaticaService {

    private final CuentaAutomaticaRepository cuentaAutomaticaRepository;
    private final CuentaContableRepository cuentaContableRepository;


    @Transactional(readOnly = true)
    public List<CuentaAutomaticaResponse> listarTodas() {
        Map<ConceptoContable, CuentaAutomatica> configuradas = cuentaAutomaticaRepository.findAll()
                .stream()
                .collect(Collectors.toMap(CuentaAutomatica::getConcepto, ca -> ca));

        return Arrays.stream(ConceptoContable.values())
                .map(concepto -> configuradas.containsKey(concepto)
                        ? CuentaAutomaticaResponse.fromEntity(configuradas.get(concepto))
                        : CuentaAutomaticaResponse.sinAsignar(concepto))
                .toList();
    }

    @Transactional
    public CuentaAutomaticaResponse asignarCuenta(ConceptoContable concepto, Long cuentaContableId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaContableId)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta contable no encontrada: " + cuentaContableId));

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
        return CuentaAutomaticaResponse.fromEntity(cuentaAutomaticaRepository.save(config));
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