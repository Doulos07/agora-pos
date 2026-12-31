package com.doulos.agora_pos.pedidos.entity;

import com.doulos.agora_pos.catalogo.entity.Producto;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "pedido_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PedidoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    PedidoItem(Pedido pedido, Producto producto, BigDecimal cantidad) {
        this.pedido = pedido;
        this.producto = producto;
        this.cantidad = cantidad.setScale(3, RoundingMode.HALF_UP);
    }
}
