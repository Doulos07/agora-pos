package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.Promocion;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "venta_items")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class VentaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_codigo_id")
    private ProductoCodigo productoCodigo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promocion_id")
    private Promocion promocion;

    @Column(columnDefinition = "text")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rubro_id", nullable = false)
    private Rubro rubro;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Builder.Default
    @Column(name = "unidades_por_bulto", nullable = false)
    private Integer unidadesPorBulto = 1;

    @Column(name = "cantidad_unidades", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadUnidades;

    @Column(name = "precio_unitario", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioUnitario;

    @Builder.Default
    @Column(name = "descuento_monto", nullable = false, precision = 14, scale = 2)
    private BigDecimal descuentoMonto = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "costo_unitario", nullable = false, precision = 14, scale = 4)
    private BigDecimal costoUnitario = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;
}