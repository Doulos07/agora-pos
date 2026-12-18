package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.caja.entity.MedioPago;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "venta_pagos")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class VentaPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medio_pago_id", nullable = false)
    private MedioPago medioPago;

    @Column(name = "monto_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoBase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal recargo = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal descuento = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    static VentaPago crear(Venta venta, MedioPago medioPago, BigDecimal montoBase, boolean omitirAjuste) {
        Objects.requireNonNull(venta, "La venta es obligatoria");
        Objects.requireNonNull(medioPago, "El medio de pago es obligatorio");
        if (montoBase == null || montoBase.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto base del pago debe ser mayor a cero");
        }

        BigDecimal base = montoBase.setScale(2, RoundingMode.HALF_UP);
        BigDecimal recargo = omitirAjuste ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : medioPago.calcularRecargo(base);
        BigDecimal descuento = omitirAjuste ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : medioPago.calcularDescuento(base);
        BigDecimal montoFinal = base.add(recargo).subtract(descuento);

        if (montoFinal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto final del pago debe ser mayor a cero");
        }

        VentaPago pago = new VentaPago();
        pago.venta = venta;
        pago.medioPago = medioPago;
        pago.montoBase = base;
        pago.recargo = recargo;
        pago.descuento = descuento;
        pago.monto = montoFinal;
        return pago;
    }
}