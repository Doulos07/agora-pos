package com.doulos.agora_pos.contabilidad.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "lineas_asiento")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class LineaAsiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asiento_id", nullable = false)
    private AsientoContable asientoContable;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_contable_id", nullable = false)
    private CuentaContable cuentaContable;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal debe;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal haber;

}
