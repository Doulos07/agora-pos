package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "venta_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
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

    @Column(name = "promocion_nombre")
    private String promocionNombre;

    @Column(columnDefinition = "text")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rubro_id", nullable = false)
    private Rubro rubro;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "unidades_por_bulto", nullable = false)
    private Integer unidadesPorBulto = 1;

    @Column(name = "cantidad_unidades", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadUnidades;

    @Column(name = "precio_unitario", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "descuento_monto", nullable = false, precision = 14, scale = 2)
    private BigDecimal descuentoMonto = BigDecimal.ZERO;

    @Column(name = "costo_unitario", nullable = false, precision = 14, scale = 4)
    private BigDecimal costoUnitario = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;

    static VentaItem crearDeProducto(
            Venta venta, Producto producto, ProductoCodigo productoCodigo,
            Rubro rubroSnapshot, BigDecimal cantidad, BigDecimal precioUnitario,
            Promocion promocion, BigDecimal descuentoMonto
    ) {
        Objects.requireNonNull(venta, "La venta es obligatoria");
        Objects.requireNonNull(producto, "El producto es obligatorio");
        Objects.requireNonNull(rubroSnapshot, "El rubro es obligatorio");

        int bulto = (productoCodigo != null) ? productoCodigo.getUnidadesPorBulto() : 1;
        producto.getUnidadMedida().validarCantidad(cantidad);

        BigDecimal cant = cantidad.setScale(3, RoundingMode.HALF_UP);
        BigDecimal cantUnidades = cant.multiply(BigDecimal.valueOf(bulto)).setScale(3, RoundingMode.HALF_UP);
        producto.getUnidadMedida().validarCantidad(cantUnidades);

        VentaItem item = new VentaItem();
        item.venta = venta;
        item.producto = producto;
        item.productoCodigo = productoCodigo;
        item.promocion = promocion;
        item.promocionNombre = (promocion != null) ? promocion.getNombre() : null;
        item.descripcion = producto.getNombre();
        item.rubro = rubroSnapshot;
        item.cantidad = cant;
        item.unidadesPorBulto = bulto;
        item.cantidadUnidades = cantUnidades;
        item.precioUnitario = validarNoNegativo(precioUnitario, "precio unitario").setScale(2, RoundingMode.HALF_UP);
        item.costoUnitario = producto.getPrecioCompra().setScale(4, RoundingMode.HALF_UP);
        item.aplicarDescuentoYSubtotal(descuentoMonto);
        return item;
    }

    static VentaItem crearLibre(
            Venta venta, String descripcion, Rubro rubro, BigDecimal cantidad, BigDecimal precioUnitario
    ) {
        Objects.requireNonNull(venta, "La venta es obligatoria");
        Objects.requireNonNull(rubro, "El rubro es obligatorio");
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("Un ítem libre requiere descripción");
        }
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        }

        BigDecimal cant = cantidad.setScale(3, RoundingMode.HALF_UP);

        VentaItem item = new VentaItem();
        item.venta = venta;
        item.descripcion = descripcion.trim();
        item.rubro = rubro;
        item.cantidad = cant;
        item.unidadesPorBulto = 1;
        item.cantidadUnidades = cant;
        item.precioUnitario = validarNoNegativo(precioUnitario, "precio unitario").setScale(2, RoundingMode.HALF_UP);
        item.costoUnitario = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        item.aplicarDescuentoYSubtotal(BigDecimal.ZERO);
        return item;
    }

    public BigDecimal calcularCmv() {
        return this.cantidadUnidades.multiply(this.costoUnitario).setScale(2, RoundingMode.HALF_UP);
    }

    private void aplicarDescuentoYSubtotal(BigDecimal descuento) {
        BigDecimal bruto = this.cantidad.multiply(this.precioUnitario).setScale(2, RoundingMode.HALF_UP);
        BigDecimal desc = (descuento != null ? descuento : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        if (desc.compareTo(BigDecimal.ZERO) < 0 || desc.compareTo(bruto) > 0) {
            throw new IllegalArgumentException("El descuento del ítem debe estar entre 0 y el importe bruto");
        }
        this.descuentoMonto = desc;
        this.subtotal = bruto.subtract(desc);
    }

    private static BigDecimal validarNoNegativo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El " + campo + " no puede ser negativo");
        }
        return valor;
    }
}