package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CrearCuentaContableDTO;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CuentaContableService {

    private final CuentaContableRepository cuentaContableRepository;

    @Transactional
    public CuentaContableResponse crearCuentaContable(CrearCuentaContableDTO dto){

        CuentaContable padreContable = null;

        if (dto.padreId() != null) {
            padreContable = cuentaContableRepository.findByIdAndActivoTrue(dto.padreId())
                    .orElseThrow(() -> new EntityNotFoundException("No existe un padre contable con ese ID"));

            if (padreContable.getTipo() != dto.tipo()) {
                throw new IllegalArgumentException(
                        "El tipo de la cuenta (" + dto.tipo() + ") debe coincidir con el de la cuenta padre (" + padreContable.getTipo() + ")"
                );
            }
        }

        CuentaContable cuentaContable = CuentaContable.builder()
                .padre(padreContable)
                .codigo(dto.codigo())
                .nombre(dto.nombre())
                .tipo(dto.tipo())
                .imputable(dto.imputable())
                .build();

        CuentaContable  nuevaCuentaContable = cuentaContableRepository.save(cuentaContable);

        return CuentaContableResponse.fromEntity(nuevaCuentaContable);
    }


}
