package com.doulos.agora_pos.contabilidad.dto.cuentaContable;



import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CuentaContableRequest(

        Long padreId,

        @Size(max = 50, message = "El Codigo no puede superar los 50 caracteres")
        String codigo,

        @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
        String nombre,

        @NotNull(message = "El tipo de Cuenta contable es obligatorio")
        TipoCuentaContable tipo,

        @NotNull(message = "Debe indicar si la cuenta es imputable")
        Boolean imputable
) {
}
