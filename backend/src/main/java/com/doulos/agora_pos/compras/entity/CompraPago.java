package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "compra_pagos")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class CompraPago implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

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

    public static CompraPago crear(
            UUID idempotencyKey, Compra compra, CuentaFondo cuentaFondo, FormaPago formaPago,
            Usuario usuario, SesionCaja sesionCaja, BigDecimal monto, String comprobantePago
    ) {
        Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        Objects.requireNonNull(compra, "La compra es obligatoria");
        Objects.requireNonNull(cuentaFondo, "La cuenta de fondo es obligatoria");
        Objects.requireNonNull(formaPago, "La forma de pago es obligatoria");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor a cero");
        }

        CompraPago pago = new CompraPago();
        pago.idempotencyKey = idempotencyKey;
        pago.compra = compra;
        pago.cuentaFondo = cuentaFondo;
        pago.formaPago = formaPago;
        pago.usuario = usuario;
        pago.sesionCaja = sesionCaja;
        pago.monto = monto.setScale(2, RoundingMode.HALF_UP);
        pago.comprobantePago = (comprobantePago == null || comprobantePago.isBlank()) ? null : comprobantePago.trim();
        return pago;
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.COMPRA_PAGO;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return "Pago compra #" + this.compra.getId() + " - " + this.compra.getProveedor().getRazonSocial();
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        CuentaContable proveedores = resolutor.resolver(ConceptoContable.PROVEEDORES);
        return List.of(
                PartidaContable.debe(proveedores, this.monto),
                PartidaContable.haber(this.cuentaFondo.getCuentaContable(), this.monto)
        );
    }
}