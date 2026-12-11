package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "medios_pago")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class MedioPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "forma_pago")
    private FormaPago formaPago;

    @Builder.Default
    @Column(name = "es_cuenta_corriente", nullable = false)
    private boolean esCuentaCorriente = false;

    @Builder.Default
    @Column(name = "usa_fondo_caja", nullable = false)
    private boolean usaFondoCaja = false;

    @Builder.Default
    @Column(name = "recargo_porcentaje", nullable = false, precision = 5, scale = 2)
    private BigDecimal recargoPorcentaje = BigDecimal.ZERO.setScale(2);

    @Builder.Default
    @Column(name = "descuento_porcentaje", nullable = false, precision = 5, scale = 2)
    private BigDecimal descuentoPorcentaje = BigDecimal.ZERO.setScale(2);

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_fondo_id")
    private CuentaFondo cuentaFondo;

}
