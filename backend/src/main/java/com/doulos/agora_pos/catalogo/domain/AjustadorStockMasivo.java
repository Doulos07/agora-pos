package com.doulos.agora_pos.catalogo.domain;

import com.doulos.agora_pos.auth.entity.Usuario;
import java.math.BigDecimal;

@FunctionalInterface
public interface AjustadorStockMasivo {
    void registrarAjustePorDelta(Long productoId, BigDecimal delta, String motivo, Usuario usuario);
}