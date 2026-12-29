package com.doulos.agora_pos.catalogo.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

@Entity
@Table(name = "productos")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, unique = true)
    private String sku;

    @Column(nullable = false)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rubro_id", nullable = false)
    private Rubro rubro;

    @Column(unique = true)
    private Integer plu;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "unidad_medida", nullable = false)
    private UnidadMedida unidadMedida = UnidadMedida.UNIDAD;

    @Setter(AccessLevel.NONE)
    @Column(name = "precio_venta", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioVenta;

    @Setter(AccessLevel.NONE)
    @Column(name = "precio_compra", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompra;

    @Builder.Default
    @Column(name = "controla_stock", nullable = false)
    private boolean controlaStock = true;

    @Builder.Default
    @Setter(AccessLevel.NONE)
    @Column(name = "stock_actual", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockActual = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "stock_minimo", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockMinimo = BigDecimal.ZERO;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    public void actualizarStock(BigDecimal delta, boolean permiteNegativo) {
        Objects.requireNonNull(delta, "El delta de stock es obligatorio");
        if (!this.controlaStock) {
            return;
        }
        BigDecimal nuevoStock = this.stockActual.add(delta).setScale(3, RoundingMode.HALF_UP);
        if (!permiteNegativo && nuevoStock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Stock insuficiente para '" + this.nombre + "'. Disponible: " + this.stockActual
            );
        }
        this.stockActual = nuevoStock;
    }

    public Optional<HistorialPrecio> cambiarPrecios(BigDecimal nuevoPrecioCompra, BigDecimal nuevoPrecioVenta, Usuario usuario) {
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        BigDecimal compra = validarPrecio(nuevoPrecioCompra, "precio de compra");
        BigDecimal venta = validarPrecio(nuevoPrecioVenta, "precio de venta");

        // No genera historial si ambos precios permanecen iguales (RN-STK-03)
        if (this.precioCompra.compareTo(compra) == 0 && this.precioVenta.compareTo(venta) == 0) {
            return Optional.empty();
        }

        HistorialPrecio historial = HistorialPrecio.registrar(
                this, usuario, this.precioCompra, compra, this.precioVenta, venta
        );
        this.precioCompra = compra;
        this.precioVenta = venta;
        return Optional.of(historial);
    }

    private BigDecimal validarPrecio(BigDecimal precio, String campo) {
        if (precio == null || precio.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El " + campo + " no puede ser negativo");
        }
        return precio.setScale(2, RoundingMode.HALF_UP);
    }
}