package com.doulos.agora_pos.ventas.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "devolucion_items")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class DevolucionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "devolucion_id", nullable = false)
    private Devolucion devolucion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_item_id ", nullable = false)
    private VentaItem ventaItem;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "cantidad_unidades", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadUnidades;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal monto;


    @Builder.Default
    @Column(name = "reingresa_stock", nullable = false)
    private boolean reingresaStock = true;
}
