package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.catalogo.entity.Producto;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "compra_items")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CompraItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compra_id", nullable = false)
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(name = "cantidad_bultos", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadBultos;

    @Column(name = "unidades_por_bulto", nullable = false)
    private Integer unidadesPorBulto = 1;

    @Column(name = "cantidad_unidades", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadUnidades;

    @Column(name = "costo_unitario", nullable = false, precision = 14, scale = 4)
    private BigDecimal costoUnitario;



}
