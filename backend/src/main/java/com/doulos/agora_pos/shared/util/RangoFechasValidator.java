package com.doulos.agora_pos.shared.util;

import com.doulos.agora_pos.shared.exception.BusinessException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Valida rangos de fechas en listados históricos y reportes para evitar
 * consultas sin cota que degraden PostgreSQL o la memoria del servicio.
 */
public final class RangoFechasValidator {

    public static final long MAX_RANGO_DIAS = 366;

    private RangoFechasValidator() {
    }

    public static void validar(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null) {
            if (desde.isAfter(hasta)) {
                throw BusinessException.unprocessable("La fecha 'desde' no puede ser posterior a 'hasta'");
            }
            if (ChronoUnit.DAYS.between(desde, hasta) > MAX_RANGO_DIAS) {
                throw BusinessException.unprocessable(
                        "El rango de fechas no puede superar los " + MAX_RANGO_DIAS + " días"
                );
            }
        }
    }

    public static void validar(OffsetDateTime desde, OffsetDateTime hasta) {
        if (desde != null && hasta != null) {
            if (desde.isAfter(hasta)) {
                throw BusinessException.unprocessable("La fecha 'desde' no puede ser posterior a 'hasta'");
            }
            if (Duration.between(desde, hasta).toDays() > MAX_RANGO_DIAS) {
                throw BusinessException.unprocessable(
                        "El rango de fechas no puede superar los " + MAX_RANGO_DIAS + " días"
                );
            }
        }
    }
}
