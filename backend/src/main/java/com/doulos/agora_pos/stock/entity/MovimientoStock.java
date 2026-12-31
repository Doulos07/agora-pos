package com.doulos.agora_pos.stock.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.TipoMovimientoStock;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "movimientos_stock")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MovimientoStock implements Contabilizable {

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

    @Column(name = "venta_item_id")
    private Long ventaItemId;

    @Column(name = "compra_item_id")
    private Long compraItemId;

    @Column(name = "devolucion_item_id")
    private Long devolucionItemId;

    @Column(name = "pedido_item_id")
    private Long pedidoItemId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    // Factories por origen para garantizar dirección y referencias coherentes

    public static MovimientoStock paraVenta(Producto producto, Usuario usuario, BigDecimal cantidad, Long ventaItemId) {
        Objects.requireNonNull(ventaItemId, "El ID del ítem de venta es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.VENTA, DireccionMovimientoStock.SALIDA, cantidad, null, ventaItemId, null, null, null);
    }

    public static MovimientoStock paraAnulacionVenta(Producto producto, Usuario usuario, BigDecimal cantidad, Long ventaItemId) {
        Objects.requireNonNull(ventaItemId, "El ID del ítem de venta es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.ANULACION_VENTA, DireccionMovimientoStock.ENTRADA, cantidad, null, ventaItemId, null, null, null);
    }

    public static MovimientoStock paraDevolucionCliente(Producto producto, Usuario usuario, BigDecimal cantidad, Long devolucionItemId) {
        Objects.requireNonNull(devolucionItemId, "El ID del ítem de devolución es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.DEVOLUCION_CLIENTE, DireccionMovimientoStock.ENTRADA, cantidad, null, null, null, devolucionItemId, null);
    }

    public static MovimientoStock paraCompra(Producto producto, Usuario usuario, BigDecimal cantidad, Long compraItemId) {
        Objects.requireNonNull(compraItemId, "El ID del ítem de compra es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.COMPRA, DireccionMovimientoStock.ENTRADA, cantidad, null, null, compraItemId, null, null);
    }

    public static MovimientoStock paraAnulacionCompra(Producto producto, Usuario usuario, BigDecimal cantidad, Long compraItemId) {
        Objects.requireNonNull(compraItemId, "El ID del ítem de compra es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.ANULACION_COMPRA, DireccionMovimientoStock.SALIDA, cantidad, null, null, compraItemId, null, null);
    }

    public static MovimientoStock paraReservaPedido(Producto producto, Usuario usuario, BigDecimal cantidad, Long pedidoItemId) {
        Objects.requireNonNull(pedidoItemId, "El ID del ítem de pedido es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.RESERVA_PEDIDO, DireccionMovimientoStock.SALIDA, cantidad, null, null, null, null, pedidoItemId);
    }

    public static MovimientoStock paraLiberacionPedido(Producto producto, Usuario usuario, BigDecimal cantidad, Long pedidoItemId) {
        Objects.requireNonNull(pedidoItemId, "El ID del ítem de pedido es obligatorio");
        return crear(producto, usuario, TipoMovimientoStock.LIBERACION_PEDIDO, DireccionMovimientoStock.ENTRADA, cantidad, null, null, null, null, pedidoItemId);
    }

    public static MovimientoStock merma(Producto producto, Usuario usuario, BigDecimal cantidad, String motivo) {
        String motivoLimpio = exigirMotivo(motivo);
        return crear(producto, usuario, TipoMovimientoStock.MERMA, DireccionMovimientoStock.SALIDA, cantidad, motivoLimpio, null, null, null, null);
    }

    public static MovimientoStock ajuste(
            Producto producto, Usuario usuario, DireccionMovimientoStock direccion, BigDecimal cantidad, String motivo
    ) {
        Objects.requireNonNull(direccion, "La dirección del ajuste es obligatoria");
        String motivoLimpio = exigirMotivo(motivo);
        return crear(producto, usuario, TipoMovimientoStock.AJUSTE, direccion, cantidad, motivoLimpio, null, null, null, null);
    }

    public BigDecimal calcularDelta() {
        return this.direccion.aplicarSigno(this.cantidad);
    }

    // Valoriza el movimiento al costo vigente para asientos de MERMA y AJUSTE
    public BigDecimal calcularValorContable() {
        return this.cantidad.multiply(this.producto.getPrecioCompra()).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean requiereAsientoPropio() {
        return (this.tipo == TipoMovimientoStock.MERMA || this.tipo == TipoMovimientoStock.AJUSTE)
                && calcularValorContable().compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.MOVIMIENTO_STOCK;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return this.tipo + " (" + this.direccion + ") - " + this.producto.getNombre() + ": " + this.motivo;
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        if (!requiereAsientoPropio()) {
            throw new IllegalStateException("Este movimiento de stock no genera asiento contable propio");
        }

        BigDecimal monto = calcularValorContable();
        CuentaContable mercaderias = resolutor.resolver(ConceptoContable.MERCADERIAS);
        CuentaContable ajustesStock = resolutor.resolver(ConceptoContable.AJUSTES_STOCK);

        // Entrada aumenta activo mercaderías; salida imputa pérdida/ajuste
        if (this.direccion == DireccionMovimientoStock.ENTRADA) {
            return List.of(
                    PartidaContable.debe(mercaderias, monto),
                    PartidaContable.haber(ajustesStock, monto)
            );
        }
        return List.of(
                PartidaContable.debe(ajustesStock, monto),
                PartidaContable.haber(mercaderias, monto)
        );
    }

    private static MovimientoStock crear(
            Producto producto, Usuario usuario, TipoMovimientoStock tipo, DireccionMovimientoStock direccion,
            BigDecimal cantidad, String motivo, Long ventaItemId, Long compraItemId, Long devolucionItemId, Long pedidoItemId
    ) {
        Objects.requireNonNull(producto, "El producto es obligatorio");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }

        MovimientoStock m = new MovimientoStock();
        m.producto = producto;
        m.usuario = usuario;
        m.tipo = tipo;
        m.direccion = direccion;
        m.cantidad = cantidad.setScale(3, RoundingMode.HALF_UP);
        m.motivo = motivo;
        m.ventaItemId = ventaItemId;
        m.compraItemId = compraItemId;
        m.devolucionItemId = devolucionItemId;
        m.pedidoItemId = pedidoItemId;
        return m;
    }

    private static String exigirMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo es obligatorio para mermas y ajustes de stock");
        }
        return motivo.trim();
    }
}