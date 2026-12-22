package com.doulos.agora_pos.stock.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.domain.AjustadorStockMasivo;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
class AjustadorStockMasivoImpl implements AjustadorStockMasivo {

    private final MovimientoStockService movimientoStockService;

    @Override
    public void registrarAjustePorDelta(Long productoId, BigDecimal delta, String motivo, Usuario usuario) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        DireccionMovimientoStock direccion = delta.compareTo(BigDecimal.ZERO) > 0
                ? DireccionMovimientoStock.ENTRADA
                : DireccionMovimientoStock.SALIDA;

        movimientoStockService.registrarAjuste(
                new RegistrarAjusteStockRequest(productoId, direccion, delta.abs(), motivo),
                usuario
        );
    }
}