package com.doulos.agora_pos.contabilidad.domain;

@FunctionalInterface
public interface ValidadorBajaCuentaFondo {
    void validarDesactivacion(Long cuentaFondoId);
}