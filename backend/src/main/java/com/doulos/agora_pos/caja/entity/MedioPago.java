package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

@Entity
@Table(name = "medios_pago")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MedioPago {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "forma_pago")
    private FormaPago formaPago;

    @Column(name = "es_cuenta_corriente", nullable = false)
    private boolean esCuentaCorriente = false;

    @Column(name = "usa_fondo_caja", nullable = false)
    private boolean usaFondoCaja = false;

    @Column(name = "recargo_porcentaje", nullable = false, precision = 5, scale = 2)
    private BigDecimal recargoPorcentaje = BigDecimal.ZERO;

    @Column(name = "descuento_porcentaje", nullable = false, precision = 5, scale = 2)
    private BigDecimal descuentoPorcentaje = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_fondo_id")
    private CuentaFondo cuentaFondo;

    // Factories por modalidad para cumplir chk_medios_pago_configuracion
    public static MedioPago crearCuentaCorriente(String nombre, BigDecimal recargo, BigDecimal descuento) {
        MedioPago mp = crearBase(nombre, recargo, descuento);
        mp.esCuentaCorriente = true;
        return mp;
    }

    public static MedioPago crearEfectivoCaja(String nombre, BigDecimal recargo, BigDecimal descuento) {
        MedioPago mp = crearBase(nombre, recargo, descuento);
        mp.usaFondoCaja = true;
        mp.formaPago = FormaPago.EFECTIVO;
        return mp;
    }

    public static MedioPago crearFondoDirecto(
            String nombre, FormaPago formaPago, CuentaFondo cuentaFondo,
            BigDecimal recargo, BigDecimal descuento
    ) {
        Objects.requireNonNull(formaPago, "La forma de pago es obligatoria");
        Objects.requireNonNull(cuentaFondo, "La cuenta de fondo es obligatoria");
        cuentaFondo.validarOperable();

        MedioPago mp = crearBase(nombre, recargo, descuento);
        mp.formaPago = formaPago;
        mp.cuentaFondo = cuentaFondo;
        return mp;
    }

    public void actualizarDatos(String nombre, BigDecimal recargo, BigDecimal descuento) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del medio de pago es obligatorio");
        }
        this.nombre = nombre.trim();
        asignarPorcentajes(recargo, descuento);
    }

    public void activar() {
        if (this.cuentaFondo != null && !this.cuentaFondo.isActivo()) {
            throw new IllegalStateException("No se puede activar el medio de pago porque su cuenta de fondo está inactiva");
        }
        this.activo = true;
    }

    public void desactivar() {
        this.activo = false;
    }

    public void validarActivo() {
        if (!this.activo) {
            throw new IllegalStateException("El medio de pago '" + this.nombre + "' está inactivo");
        }
    }

    public void validarOperable() {
        validarActivo();
        if (this.cuentaFondo != null) {
            this.cuentaFondo.validarOperable();
        }
    }

    // Resuelve el ID del fondo sin inicializar su proxy antes del lock FOR UPDATE
    public Optional<Long> resolverCuentaFondoId(SesionCaja sesionCaja) {
        validarActivo();
        if (this.esCuentaCorriente) {
            return Optional.empty();
        }
        if (this.usaFondoCaja) {
            if (sesionCaja == null || sesionCaja.getEstado() != EstadoCaja.ABIERTA) {
                throw new IllegalStateException("El medio '" + this.nombre + "' requiere una sesión de caja ABIERTA");
            }
            return Optional.of(sesionCaja.getCaja().getCuentaFondo().getId());
        }
        return Optional.of(this.cuentaFondo.getId());
    }

    // Resuelve el fondo a impactar (vacío si es cuenta corriente)
    public Optional<CuentaFondo> resolverCuentaFondo(SesionCaja sesionCaja) {
        validarOperable();
        if (this.esCuentaCorriente) {
            return Optional.empty();
        }
        if (this.usaFondoCaja) {
            if (sesionCaja == null || sesionCaja.getEstado() != EstadoCaja.ABIERTA) {
                throw new IllegalStateException("El medio '" + this.nombre + "' requiere una sesión de caja ABIERTA");
            }
            CuentaFondo fondoCaja = sesionCaja.getCaja().getCuentaFondo();
            fondoCaja.validarOperable();
            return Optional.of(fondoCaja);
        }
        return Optional.of(this.cuentaFondo);
    }

    public BigDecimal calcularRecargo(BigDecimal montoBase) {
        validarMontoBase(montoBase);
        return montoBase.multiply(this.recargoPorcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularDescuento(BigDecimal montoBase) {
        validarMontoBase(montoBase);
        return montoBase.multiply(this.descuentoPorcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    private static MedioPago crearBase(String nombre, BigDecimal recargo, BigDecimal descuento) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del medio de pago es obligatorio");
        }
        MedioPago mp = new MedioPago();
        mp.nombre = nombre.trim();
        mp.asignarPorcentajes(recargo, descuento);
        return mp;
    }

    private void asignarPorcentajes(BigDecimal recargo, BigDecimal descuento) {
        BigDecimal rec = (recargo != null ? recargo : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal desc = (descuento != null ? descuento : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        if (rec.compareTo(BigDecimal.ZERO) < 0 || desc.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los porcentajes no pueden ser negativos");
        }
        if (desc.compareTo(CIEN) >= 0) {
            throw new IllegalArgumentException("El porcentaje de descuento debe ser menor al 100%");
        }
        // RN-PRO-02: recargo y descuento son mutuamente excluyentes
        if (rec.compareTo(BigDecimal.ZERO) > 0 && desc.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalArgumentException("Un medio de pago no puede tener recargo y descuento al mismo tiempo");
        }
        this.recargoPorcentaje = rec;
        this.descuentoPorcentaje = desc;
    }

    private void validarMontoBase(BigDecimal montoBase) {
        if (montoBase == null || montoBase.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto base debe ser mayor a cero");
        }
    }
}