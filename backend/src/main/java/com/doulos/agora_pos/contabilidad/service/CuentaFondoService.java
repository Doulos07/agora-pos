package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CuentaFondoService {

    private final CuentaFondoRepository cuentaFondoRepository;

    @Transactional(readOnly = true)
    public CuentaFondo obtenerFondoEfectivoActivo(Long id) {
        CuentaFondo fondo = cuentaFondoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Cuenta de fondo no encontrada con id: " + id
                ));

        if (!fondo.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La cuenta de fondo seleccionada está inactiva"
            );
        }

        if (fondo.getTipo() != TipoCuentaFondo.EFECTIVO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Una caja física solo puede vincularse a una cuenta de fondo de tipo EFECTIVO"
            );
        }

        return fondo;
    }
}