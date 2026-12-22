package com.doulos.agora_pos.stock.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AjustadorStockMasivoImplTest {

    @Mock private MovimientoStockService movimientoStockService;
    @InjectMocks private AjustadorStockMasivoImpl ajustador;

    private final Usuario usuario = Usuario.builder()
            .id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();

    @Test
    @DisplayName("Ignora delta nulo o cero sin invocar MovimientoStockService")
    void registrarAjustePorDelta_nuloOCero_noInvocaServicio() {
        ajustador.registrarAjustePorDelta(10L, null, "Excel", usuario);
        ajustador.registrarAjustePorDelta(10L, BigDecimal.ZERO, "Excel", usuario);
        ajustador.registrarAjustePorDelta(10L, new BigDecimal("0.000"), "Excel", usuario);

        verifyNoInteractions(movimientoStockService);
    }

    @Test
    @DisplayName("Delta positivo delega ENTRADA y delta negativo delega SALIDA con magnitud absoluta")
    void registrarAjustePorDelta_positivoYNegativo_mapeaDireccionYCantidad() {
        ajustador.registrarAjustePorDelta(10L, new BigDecimal("4.000"), "Ajuste Excel", usuario);
        ajustador.registrarAjustePorDelta(11L, new BigDecimal("-2.500"), "Ajuste Excel", usuario);

        ArgumentCaptor<RegistrarAjusteStockRequest> captor = ArgumentCaptor.forClass(RegistrarAjusteStockRequest.class);
        verify(movimientoStockService, times(2)).registrarAjuste(captor.capture(), eq(usuario));

        RegistrarAjusteStockRequest entrada = captor.getAllValues().get(0);
        assertEquals(10L, entrada.productoId());
        assertEquals(DireccionMovimientoStock.ENTRADA, entrada.direccion());
        assertEquals(0, new BigDecimal("4.000").compareTo(entrada.cantidad()));
        assertEquals("Ajuste Excel", entrada.motivo());

        RegistrarAjusteStockRequest salida = captor.getAllValues().get(1);
        assertEquals(11L, salida.productoId());
        assertEquals(DireccionMovimientoStock.SALIDA, salida.direccion());
        assertEquals(0, new BigDecimal("2.500").compareTo(salida.cantidad()));
    }
}