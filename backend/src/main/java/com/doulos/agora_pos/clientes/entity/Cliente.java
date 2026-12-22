package com.doulos.agora_pos.clientes.entity;

import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "clientes")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String dni;

    @Column(name = "nombre_completo", nullable = false)
    private String nombreCompleto;

    @Column(length = 50)
    private String telefono;

    @Column(name = "telefono_opcional", length = 50)
    private String telefonoOpcional;

    @Setter(AccessLevel.NONE)
    @Column(name = "limite_credito", nullable = false, precision = 14, scale = 2)
    private BigDecimal limiteCredito;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private boolean activo = true;

    public Cliente(
            String dni, String nombreCompleto, String telefono,
            String telefonoOpcional, BigDecimal limiteCredito
    ) {
        this.dni = dni;
        this.nombreCompleto = nombreCompleto;
        this.telefono = telefono;
        this.telefonoOpcional = telefonoOpcional;
        this.saldo = BigDecimal.ZERO;
        this.activo = true;
        this.actualizarLimiteCredito(limiteCredito);
    }

    public void validarActivo() {
        if (!this.activo) {
            throw BusinessException.unprocessable("El cliente '" + this.nombreCompleto + "' está inactivo");
        }
    }

    public void actualizarLimiteCredito(BigDecimal nuevoLimite) {
        if (nuevoLimite == null || nuevoLimite.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El límite de crédito no puede ser negativo");
        }
        this.limiteCredito = nuevoLimite.setScale(2, RoundingMode.HALF_UP);
    }

    // RN-FIA-02: valida que la nueva deuda no supere el límite de crédito
    public void cargarDeuda(BigDecimal monto) {
        validarActivo();
        BigDecimal importe = validarMontoPositivo(monto);
        BigDecimal nuevoSaldo = this.saldo.add(importe);
        if (nuevoSaldo.compareTo(this.limiteCredito) > 0) {
            throw BusinessException.unprocessable(
                    "El pago excede el límite de crédito de '" + this.nombreCompleto
                            + "'. Disponible: $" + this.limiteCredito.subtract(this.saldo)
            );
        }
        this.saldo = nuevoSaldo;
    }

    // RN-FIA-03: permite quedar negativo (saldo a favor del cliente)
    public void acreditarSaldo(BigDecimal monto) {
        BigDecimal importe = validarMontoPositivo(monto);
        this.saldo = this.saldo.subtract(importe);
    }

    public void activar() {
        this.activo = true;
    }

    // RN-FIA-06: impide desactivar si mantiene deuda o saldo a favor
    public void desactivar() {
        if (this.saldo.compareTo(BigDecimal.ZERO) != 0) {
            throw BusinessException.conflict(
                    "No se puede desactivar el cliente porque tiene saldo pendiente ($" + this.saldo + ")"
            );
        }
        this.activo = false;
    }

    private BigDecimal validarMontoPositivo(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }
        return monto.setScale(2, RoundingMode.HALF_UP);
    }
}