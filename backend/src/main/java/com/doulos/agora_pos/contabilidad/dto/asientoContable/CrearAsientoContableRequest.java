package com.doulos.agora_pos.contabilidad.dto.asientoContable;

import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.CrearLineaAsientoRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CrearAsientoContableRequest(
        @NotBlank(message = "La descripción del asiento es obligatoria")
        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
        String descripcion,

        @NotEmpty(message = "El asiento debe tener al menos dos líneas")
        @Size(min = 2, message = "El asiento debe tener al menos dos líneas")
        List<@NotNull @Valid CrearLineaAsientoRequest> lineas
) {
}
