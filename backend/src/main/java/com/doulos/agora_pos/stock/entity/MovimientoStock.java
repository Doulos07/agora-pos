package com.doulos.agora_pos.stock.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.TipoMovimientoStock;
import com.doulos.agora_pos.ventas.entity.Devolucion;
import com.doulos.agora_pos.ventas.entity.Venta;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "movimientos_stock")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private TipoMovimientoStock tipo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private DireccionMovimientoStock direccion;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_item_id")
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compra_item_id")
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucion_item_id")
    private Devolucion devolucion;

}
