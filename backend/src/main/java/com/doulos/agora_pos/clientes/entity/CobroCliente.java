package com.doulos.agora_pos.clientes.entity;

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
@Table(name = "cobros_cliente")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class CobroCliente implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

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

    @Column(columnDefinition = "text")
    private String observacion;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    public static CobroCliente crear(
            UUID idempotencyKey, Cliente cliente, CuentaFondo cuentaFondo, FormaPago formaPago,
            Usuario usuario, SesionCaja sesionCaja, BigDecimal monto,
            String comprobantePago, String observacion
    ) {
        Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        Objects.requireNonNull(cliente, "El cliente es obligatorio");
        Objects.requireNonNull(cuentaFondo, "La cuenta de fondo es obligatoria");
        Objects.requireNonNull(formaPago, "La forma de pago es obligatoria");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto del cobro debe ser mayor a cero");
        }

        CobroCliente cobro = new CobroCliente();
        cobro.idempotencyKey = idempotencyKey;
        cobro.cliente = cliente;
        cobro.cuentaFondo = cuentaFondo;
        cobro.formaPago = formaPago;
        cobro.usuario = usuario;
        cobro.sesionCaja = sesionCaja;
        cobro.monto = monto.setScale(2, RoundingMode.HALF_UP);
        cobro.comprobantePago = normalizar(comprobantePago);
        cobro.observacion = normalizar(observacion);
        return cobro;
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.COBRO_CLIENTE;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return "Cobro cuenta corriente - " + this.cliente.getNombreCompleto();
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        CuentaContable cuentaDeudores = resolutor.resolver(ConceptoContable.DEUDORES);
        return List.of(
                PartidaContable.debe(this.cuentaFondo.getCuentaContable(), this.monto),
                PartidaContable.haber(cuentaDeudores, this.monto)
        );
    }

    private static String normalizar(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}