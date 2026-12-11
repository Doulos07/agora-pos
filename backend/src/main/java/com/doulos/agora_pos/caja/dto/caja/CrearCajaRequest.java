package com.doulos.agora_pos.caja.dto.caja;

import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearCajaRequest(
        @NotBlank(message = "El nombre de la caja es obligatorio")
        @Size(max = 100)
        String nombre,

        @Size(max = 255)
        String ubicacion,

        @NotNull(message = "La cuenta de fondo es obligatoria")
        Long cuentaFondoId
) {
    // Convierte el Request + CuentaFondo en la entidad lista para guardar
    public Caja toEntity(CuentaFondo cuentaFondo) {
        return Caja.builder()
                .nombre(nombre.trim())
                .ubicacion(ubicacion != null && !ubicacion.isBlank() ? ubicacion.trim() : null)
                .cuentaFondo(cuentaFondo)
                .build();
    }
}
