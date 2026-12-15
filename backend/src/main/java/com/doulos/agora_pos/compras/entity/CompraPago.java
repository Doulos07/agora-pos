package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.OffsetDateTime;

@Entity
@Table(name = "compra_pagos")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CompraPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_fondo_id", nullable = false)
    private CuentaFondo cuentaFondo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "forma_pago", nullable = false)
    private FormaPago formaPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sesion_caja_id")
    private SesionCaja sesionCaja;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(name = "comprobante_pago", length = 200)
    private String comprobantePago;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;
}
