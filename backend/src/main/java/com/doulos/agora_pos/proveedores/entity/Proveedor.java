package com.doulos.agora_pos.proveedores.entity;

import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "proveedores")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "razon_social", nullable = false)
    private String razonSocial;

    @Column(name = "nombre_fantasia")
    private String nombreFantasia;

    @Column(unique = true, length = 20)
    private String cuit;

    @Column(nullable = false, length = 50)
    private String telefono;

    @Column(name = "telefono_opcional", length = 50)
    private String telefonoOpcional;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private boolean activo = true;

    public void validarActivo() {
        if (!this.activo) {
            throw BusinessException.unprocessable("El proveedor '" + this.razonSocial + "' está inactivo");
        }
    }

    // Suma el total de una compra confirmada a la deuda con el proveedor
    public void registrarDeuda(BigDecimal monto) {
        validarActivo();
        this.saldo = this.saldo.add(validarMontoPositivo(monto));
    }

    // Resta el importe de un pago o de una anulación de compra
    public void descontarDeuda(BigDecimal monto) {
        this.saldo = this.saldo.subtract(validarMontoPositivo(monto));
    }

    public void activar() {
        this.activo = true;
    }

    // RN-COM-07: impide desactivar si mantiene saldo distinto de cero
    public void desactivar() {
        if (this.saldo.compareTo(BigDecimal.ZERO) != 0) {
            throw BusinessException.conflict(
                    "No se puede desactivar el proveedor porque tiene saldo pendiente ($" + this.saldo + ")"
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