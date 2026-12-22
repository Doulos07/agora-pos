package com.doulos.agora_pos.contabilidad.dto.reporte;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LibroMayorResponse(
        Long cuentaContableId,
        String codigo,
        String nombre,
        TipoCuentaContable tipo,
        LocalDate desde,
        LocalDate hasta,
        String zonaHoraria,
        BigDecimal saldoAnterior,
        BigDecimal totalDebe,
        BigDecimal totalHaber,
        BigDecimal saldoFinal,
        List<LibroMayorMovimientoResponse> movimientos
) {}