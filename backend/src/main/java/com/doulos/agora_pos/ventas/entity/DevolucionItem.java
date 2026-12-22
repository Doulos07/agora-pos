package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "devolucion_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DevolucionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "devolucion_id", nullable = false)
    private Devolucion devolucion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_item_id", nullable = false)
    private VentaItem ventaItem;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "cantidad_unidades", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadUnidades;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monto;

    @Column(name = "reingresa_stock", nullable = false)
    private boolean reingresaStock = true;

    // Constructor package-private: solo lo instancia Devolucion
    public DevolucionItem(
            Devolucion devolucion, VentaItem ventaItem, BigDecimal cantidad,
            BigDecimal montoYaDevuelto, boolean reingresaStock
    ) {
        Objects.requireNonNull(devolucion, "La devolución es obligatoria");
        Objects.requireNonNull(ventaItem, "El ítem de venta es obligatorio");
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad a devolver debe ser mayor a cero");
        }

        if (ventaItem.getProducto() != null) {
            ventaItem.getProducto().getUnidadMedida().validarCantidad(cantidad);
        }

        BigDecimal cant = cantidad.setScale(3, RoundingMode.HALF_UP);
        BigDecimal cantUnidades = cant.multiply(BigDecimal.valueOf(ventaItem.getUnidadesPorBulto()))
                .setScale(3, RoundingMode.HALF_UP);

        // RN-VEN-04: absorbe centavos residuales si se devuelve el saldo restante
        BigDecimal montoCalculado = (montoYaDevuelto != null)
                ? ventaItem.getSubtotal().subtract(montoYaDevuelto).setScale(2, RoundingMode.HALF_UP)
                : ventaItem.getSubtotal().multiply(cant).divide(ventaItem.getCantidad(), 2, RoundingMode.HALF_UP);

        if (montoCalculado.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.unprocessable("El monto calculado del ítem devuelto debe ser mayor a cero");
        }

        // RN-VEN-05 y RN-STK-02: ítems libres o sin control de stock no reingresan
        boolean efectivoReingreso = reingresaStock
                && ventaItem.getProducto() != null
                && ventaItem.getProducto().isControlaStock();

        this.devolucion = devolucion;
        this.ventaItem = ventaItem;
        this.cantidad = cant;
        this.cantidadUnidades = cantUnidades;
        this.monto = montoCalculado;
        this.reingresaStock = efectivoReingreso;
    }

    public BigDecimal calcularCmvReversible() {
        if (!this.reingresaStock) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return this.cantidadUnidades.multiply(this.ventaItem.getCostoUnitario())
                .setScale(2, RoundingMode.HALF_UP);
    }
}