package com.doulos.agora_pos.contabilidad.dto.cuentaContable;



import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CuentaContableRequest(

        Long padreId,

        @NotBlank(message = "El código es obligatorio")
        @Size(max = 50, message = "El código no puede superar los 50 caracteres")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 255, message = "El nombre no puede superar los 255 caracteres")
        String nombre,

        @NotNull(message = "El tipo de Cuenta contable es obligatorio")
        TipoCuentaContable tipo,

        @NotNull(message = "Debe indicar si la cuenta es imputable")
        Boolean imputable
) {
}
