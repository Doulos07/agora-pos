package com.doulos.agora_pos.contabilidad.repository;

import com.doulos.agora_pos.contabilidad.entity.CuentaAutomatica;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CuentaAutomaticaRepository extends JpaRepository<CuentaAutomatica, ConceptoContable> {
    Optional<CuentaAutomatica> findByConcepto(ConceptoContable concepto);
    List<CuentaAutomatica> findByConceptoIn(Collection<ConceptoContable> conceptos);
    boolean existsByCuentaContableId(Long cuentaContableId);
}
