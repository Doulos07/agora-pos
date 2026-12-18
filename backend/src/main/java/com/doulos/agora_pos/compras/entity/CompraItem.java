package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.catalogo.entity.Producto;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "compra_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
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

    static CompraItem crear(
            Compra compra, Producto producto, BigDecimal cantidadBultos,
            Integer unidadesPorBulto, BigDecimal costoUnitario
    ) {
        Objects.requireNonNull(compra, "La compra es obligatoria");
        Objects.requireNonNull(producto, "El producto es obligatorio");
        if (cantidadBultos == null || cantidadBultos.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad de bultos debe ser mayor a cero");
        }
        if (unidadesPorBulto == null || unidadesPorBulto <= 0) {
            throw new IllegalArgumentException("Las unidades por bulto deben ser mayores a cero");
        }
        if (costoUnitario == null || costoUnitario.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El costo unitario no puede ser negativo");
        }

        BigDecimal bultos = cantidadBultos.setScale(3, RoundingMode.HALF_UP);
        BigDecimal unidades = bultos.multiply(BigDecimal.valueOf(unidadesPorBulto)).setScale(3, RoundingMode.HALF_UP);
        producto.getUnidadMedida().validarCantidad(unidades);

        CompraItem item = new CompraItem();
        item.compra = compra;
        item.producto = producto;
        item.cantidadBultos = bultos;
        item.unidadesPorBulto = unidadesPorBulto;
        item.cantidadUnidades = unidades;
        item.costoUnitario = costoUnitario.setScale(4, RoundingMode.HALF_UP);
        return item;
    }

    // RN-COM-03: subtotal redondeado a 2 decimales
    public BigDecimal calcularSubtotal() {
        return this.cantidadUnidades.multiply(this.costoUnitario).setScale(2, RoundingMode.HALF_UP);
    }
}