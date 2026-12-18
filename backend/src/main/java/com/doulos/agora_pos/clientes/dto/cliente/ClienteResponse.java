package com.doulos.agora_pos.clientes.dto.cliente;

import com.doulos.agora_pos.clientes.entity.Cliente;

import java.math.BigDecimal;

public record ClienteResponse(
        Long id,
        String dni,
        String nombreCompleto,
        String telefono,
        String telefonoOpcional,
        BigDecimal limiteCredito,
        BigDecimal saldo,
        BigDecimal creditoDisponible,
        boolean activo
) {
    public static ClienteResponse fromEntity(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getDni(),
                c.getNombreCompleto(),
                c.getTelefono(),
                c.getTelefonoOpcional(),
                c.getLimiteCredito(),
                c.getSaldo(),
                c.getLimiteCredito().subtract(c.getSaldo()),
                c.isActivo()
        );
    }
}