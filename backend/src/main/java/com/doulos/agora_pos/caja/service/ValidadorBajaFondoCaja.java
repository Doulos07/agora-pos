package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.contabilidad.domain.ValidadorBajaCuentaFondo;
import com.doulos.agora_pos.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ValidadorBajaFondoCaja implements ValidadorBajaCuentaFondo {

    private final CajaRepository cajaRepository;
    private final MedioPagoRepository medioPagoRepository;

    @Override
    public void validarDesactivacion(Long cuentaFondoId) {
        if (cajaRepository.existsByCuentaFondoIdAndActivoTrue(cuentaFondoId)) {
            throw BusinessException.conflict(
                    "No se puede desactivar la cuenta de fondo porque está vinculada a una caja física activa"
            );
        }
        if (medioPagoRepository.existsByCuentaFondoIdAndActivoTrue(cuentaFondoId)) {
            throw BusinessException.conflict(
                    "No se puede desactivar la cuenta de fondo porque está vinculada a un medio de pago activo"
            );
        }
    }
}