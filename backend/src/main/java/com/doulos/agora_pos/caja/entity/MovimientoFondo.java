package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "movimientos_fondo")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING, length = 30)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public abstract class MovimientoFondo implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    // Solo lectura para Hibernate; el valor en BD lo escribe @DiscriminatorValue
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", insertable = false, updatable = false)
    private TipoMovimientoFondo tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_origen_id")
    protected CuentaFondo cuentaFondoOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_destino_id")
    protected CuentaFondo cuentaFondoDestino;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_contable_contrapartida_id")
    protected CuentaContable cuentaContableContrapartida;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sesion_caja_id")
    private SesionCaja sesionCaja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private String motivo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    protected MovimientoFondo(
            TipoMovimientoFondo tipo, UUID idempotencyKey, SesionCaja sesionCaja,
            Usuario usuario, BigDecimal monto, String motivo
    ) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo es obligatorio");
        }
        this.tipo = Objects.requireNonNull(tipo, "El tipo es obligatorio");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        this.sesionCaja = sesionCaja;
        this.usuario = Objects.requireNonNull(usuario, "El usuario es obligatorio");
        this.monto = monto.setScale(2, RoundingMode.HALF_UP);
        this.motivo = motivo.trim();
    }

    // Contrato polimórfico resuelto por cada subclase
    public abstract void aplicarSaldos();

    protected abstract CuentaContable cuentaDebe();

    protected abstract CuentaContable cuentaHaber();

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.MOVIMIENTO_FONDO;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return this.tipo + ": " + this.motivo;
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        return List.of(
                PartidaContable.debe(cuentaDebe(), this.monto),
                PartidaContable.haber(cuentaHaber(), this.monto)
        );
    }
}