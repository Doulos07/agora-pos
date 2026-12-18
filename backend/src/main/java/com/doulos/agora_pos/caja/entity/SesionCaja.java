package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "sesiones_caja")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class SesionCaja implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caja_id", nullable = false)
    private Caja caja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_apertura_id", nullable = false)
    private Usuario usuarioApertura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_cierre_id")
    private Usuario usuarioCierre;

    @Column(name = "monto_inicial", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoInicial;

    @Column(name = "efectivo_declarado", precision = 14, scale = 2)
    private BigDecimal efectivoDeclarado;

    @Column(name = "efectivo_esperado", precision = 14, scale = 2)
    private BigDecimal efectivoEsperado;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoCaja estado = EstadoCaja.ABIERTA;

    @CreationTimestamp
    @Column(name = "fecha_apertura", nullable = false, updatable = false)
    private OffsetDateTime fechaApertura;

    @Column(name = "fecha_cierre")
    private OffsetDateTime fechaCierre;

    public BigDecimal cerrar(Usuario usuarioCierre, BigDecimal efectivoEsperado, BigDecimal efectivoDeclarado) {
        if (this.estado != EstadoCaja.ABIERTA) {
            throw new IllegalStateException("La sesión de caja ya se encuentra cerrada");
        }
        if (efectivoDeclarado == null || efectivoDeclarado.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El efectivo declarado no puede ser negativo");
        }

        this.usuarioCierre = Objects.requireNonNull(usuarioCierre, "El usuario de cierre es obligatorio");
        this.efectivoEsperado = Objects.requireNonNull(efectivoEsperado, "El efectivo esperado es obligatorio")
                .setScale(2, RoundingMode.HALF_UP);
        this.efectivoDeclarado = efectivoDeclarado.setScale(2, RoundingMode.HALF_UP);
        this.estado = EstadoCaja.CERRADA;
        this.fechaCierre = OffsetDateTime.now(ZoneOffset.UTC);

        return calcularDiferencia();
    }

    public BigDecimal calcularDiferencia() {
        if (this.efectivoDeclarado == null || this.efectivoEsperado == null) {
            return null;
        }
        return this.efectivoDeclarado.subtract(this.efectivoEsperado);
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.SESION_CAJA;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return "Diferencia de arqueo - Sesión #" + this.id;
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        BigDecimal diferencia = calcularDiferencia();
        if (diferencia == null || diferencia.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalStateException("La sesión no registra diferencia de arqueo");
        }

        CuentaContable cuentaFondo = this.caja.getCuentaFondo().getCuentaContable();
        CuentaContable cuentaDiferencia = resolutor.resolver(ConceptoContable.DIFERENCIA_CAJA);
        BigDecimal monto = diferencia.abs();

        // Sobrante (> 0) ingresa al fondo; faltante (< 0) sale del fondo contra pérdida
        if (diferencia.compareTo(BigDecimal.ZERO) > 0) {
            return List.of(
                    PartidaContable.debe(cuentaFondo, monto),
                    PartidaContable.haber(cuentaDiferencia, monto)
            );
        }
        return List.of(
                PartidaContable.debe(cuentaDiferencia, monto),
                PartidaContable.haber(cuentaFondo, monto)
        );
    }
}