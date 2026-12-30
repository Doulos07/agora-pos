package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaAutomatica.CuentaAutomaticaResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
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
    private final CuentaFondoRepository cuentaFondoRepository;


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
        cuenta.validarOperable();
        // RN-CON-08 / RN-CON-10: una cuenta contable ligada 1:1 a un fondo no debe reutilizarse en cuentas automáticas
        if (cuentaFondoRepository.existsByCuentaContableId(cuentaContableId)) {
            throw BusinessException.conflict(
                    "La cuenta contable ya está asociada a una cuenta de fondo y no puede asignarse a un concepto automático"
            );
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
        cuenta.validarOperable();
        return cuenta;
    }

    public Set<Long> obtenerIdsCuentasDeSubmayor(Set<ConceptoContable> conceptosSubmayor) {
        return cuentaAutomaticaRepository.findByConceptoIn(conceptosSubmayor).stream()
                .map(ca -> ca.getCuentaContable().getId())
                .collect(Collectors.toSet());
    }
}