package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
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

    @Column(nullable = false, unique = true)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoCuentaFondo tipo;

    @Builder.Default
    @Column(name = "saldo_actual", nullable = false, precision = 14, scale = 2)
    private BigDecimal saldoActual =  BigDecimal.ZERO.setScale(2);

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    // Relacion

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_contable_id", nullable = false)
    private CuentaContable cuentaContable;
}
