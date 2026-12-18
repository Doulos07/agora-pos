package com.doulos.agora_pos.proveedores.dto;

import com.doulos.agora_pos.proveedores.entity.Proveedor;

import java.math.BigDecimal;

public record ProveedorResponse(
        Long id,
        String razonSocial,
        String nombreFantasia,
        String cuit,
        String telefono,
        String telefonoOpcional,
        BigDecimal saldo,
        boolean activo
) {
    public static ProveedorResponse fromEntity(Proveedor p) {
        return new ProveedorResponse(
                p.getId(),
                p.getRazonSocial(),
                p.getNombreFantasia(),
                p.getCuit(),
                p.getTelefono(),
                p.getTelefonoOpcional(),
                p.getSaldo(),
                p.isActivo()
        );
    }
}