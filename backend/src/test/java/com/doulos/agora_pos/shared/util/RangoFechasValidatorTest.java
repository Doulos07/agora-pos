package com.doulos.agora_pos.shared.util;

import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class RangoFechasValidatorTest {

    @Test
    @DisplayName("Permite rango LocalDate nulo o de hasta 366 días inclusive")
    void validarLocalDate_rangoValido_noLanza() {
        assertDoesNotThrow(() -> RangoFechasValidator.validar((LocalDate) null, null));
        assertDoesNotThrow(() -> RangoFechasValidator.validar(LocalDate.of(2026, 1, 1), null));
        assertDoesNotThrow(() -> RangoFechasValidator.validar(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 1).plusDays(RangoFechasValidator.MAX_RANGO_DIAS)
        ));
    }

    @Test
    @DisplayName("Rechaza LocalDate invertido o mayor a 366 días con 422")
    void validarLocalDate_rangoInvalido_lanza422() {
        BusinessException invertido = assertThrows(BusinessException.class, () ->
                RangoFechasValidator.validar(LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1))
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, invertido.getStatus());

        BusinessException excedido = assertThrows(BusinessException.class, () ->
                RangoFechasValidator.validar(
                        LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 1).plusDays(RangoFechasValidator.MAX_RANGO_DIAS + 1)
                )
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, excedido.getStatus());
    }

    @Test
    @DisplayName("Rechaza OffsetDateTime invertido o mayor a 366 días con 422")
    void validarOffsetDateTime_rangoInvalido_lanza422() {
        OffsetDateTime base = OffsetDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);

        assertDoesNotThrow(() -> RangoFechasValidator.validar(base, base.plusDays(RangoFechasValidator.MAX_RANGO_DIAS)));

        BusinessException invertido = assertThrows(BusinessException.class, () ->
                RangoFechasValidator.validar(base.plusSeconds(1), base)
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, invertido.getStatus());

        BusinessException excedido = assertThrows(BusinessException.class, () ->
                RangoFechasValidator.validar(base, base.plusDays(RangoFechasValidator.MAX_RANGO_DIAS + 1))
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, excedido.getStatus());
    }
}
