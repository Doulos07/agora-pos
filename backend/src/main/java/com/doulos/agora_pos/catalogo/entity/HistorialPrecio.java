package com.doulos.agora_pos.catalogo.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "historial_precios")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class HistorialPrecio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "precio_compra_anterior", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompraAnterior;

    @Column(name = "precio_compra_nuevo", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompraNuevo;

    @Column(name = "precio_venta_anterior", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioVentaAnterior;

    @Column(name = "precio_venta_nuevo", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioVentaNuevo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    static HistorialPrecio registrar(
            Producto producto, Usuario usuario,
            BigDecimal compraAnterior, BigDecimal compraNuevo,
            BigDecimal ventaAnterior, BigDecimal ventaNuevo
    ) {
        HistorialPrecio h = new HistorialPrecio();
        h.producto = Objects.requireNonNull(producto, "El producto es obligatorio");
        h.usuario = Objects.requireNonNull(usuario, "El usuario es obligatorio");
        h.precioCompraAnterior = compraAnterior;
        h.precioCompraNuevo = compraNuevo;
        h.precioVentaAnterior = ventaAnterior;
        h.precioVentaNuevo = ventaNuevo;
        return h;
    }
}