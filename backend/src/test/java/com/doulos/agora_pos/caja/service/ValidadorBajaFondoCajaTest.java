package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidadorBajaFondoCajaTest {

    @Mock private CajaRepository cajaRepository;
    @Mock private MedioPagoRepository medioPagoRepository;
    @InjectMocks private ValidadorBajaFondoCaja validador;

    @Test
    @DisplayName("Bloquea baja si hay caja física o medio de pago activos y permite si está libre")
    void validarDesactivacion_particiones() {
        when(cajaRepository.existsByCuentaFondoIdAndActivoTrue(1L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> validador.validarDesactivacion(1L)).getStatus());

        when(cajaRepository.existsByCuentaFondoIdAndActivoTrue(1L)).thenReturn(false);
        when(medioPagoRepository.existsByCuentaFondoIdAndActivoTrue(1L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> validador.validarDesactivacion(1L)).getStatus());

        when(medioPagoRepository.existsByCuentaFondoIdAndActivoTrue(1L)).thenReturn(false);
        assertDoesNotThrow(() -> validador.validarDesactivacion(1L));
    }
}