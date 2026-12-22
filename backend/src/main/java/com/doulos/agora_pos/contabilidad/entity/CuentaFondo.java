package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "cuentas_fondo")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CuentaFondo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_contable_id", nullable = false)
    private CuentaContable cuentaContable;

    @Column(nullable = false, unique = true)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoCuentaFondo tipo;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(name = "saldo_actual", nullable = false, precision = 14, scale = 2)
    private BigDecimal saldoActual = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    // =====================

    public void validarOperable() {
        if (!this.activo) {
            throw new IllegalStateException("La cuenta de fondo '" + this.nombre + "' está inactiva");
        }
        this.cuentaContable.validarOperable();
    }

    public void debitar(BigDecimal monto) {
        validarOperable();
        validarMontoPositivo(monto);
        if (this.tipo == TipoCuentaFondo.EFECTIVO && this.saldoActual.compareTo(monto) < 0) {
            throw new IllegalStateException(
                    "Saldo insuficiente en '" + this.nombre + "'. Disponible: " + this.saldoActual
            );
        }
        this.saldoActual = this.saldoActual.subtract(monto);
    }

    public void acreditar(BigDecimal monto) {
        validarOperable();
        validarMontoPositivo(monto);
        this.saldoActual = this.saldoActual.add(monto);
    }

    public void impactar(BigDecimal debe, BigDecimal haber) {
        validarOperable();
        BigDecimal nuevoSaldo = this.saldoActual.add(debe).subtract(haber);
        if (this.tipo == TipoCuentaFondo.EFECTIVO && nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Saldo insuficiente en efectivo en '" + this.nombre + "'");
        }
        this.saldoActual = nuevoSaldo;
    }

    public void actualizarNombre(String nuevoNombre) {
        if (nuevoNombre == null || nuevoNombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la cuenta de fondo es obligatorio");
        }
        this.nombre = nuevoNombre.trim();
    }

    public void activar() {
        this.cuentaContable.validarOperable();
        this.activo = true;
    }

    public void desactivar() {
        if (this.saldoActual.compareTo(BigDecimal.ZERO) != 0) {
            throw BusinessException.conflict(
                    "No se puede desactivar la cuenta de fondo '" + this.nombre
                            + "' porque tiene saldo pendiente ($" + this.saldoActual + ")"
            );
        }
        this.activo = false;
    }

    private void validarMontoPositivo(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }
    }
}
