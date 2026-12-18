package com.doulos.agora_pos.catalogo.entity.promocion;

import com.doulos.agora_pos.catalogo.entity.Producto;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "promocion_productos")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PromocionProducto {

    @EmbeddedId
    private PromocionProductoId id;

    @MapsId("promocionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "promocion_id", nullable = false)
    private Promocion promocion;

    @MapsId("productoId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(name = "cantidad_requerida", nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadRequerida = BigDecimal.ONE;

    public PromocionProducto(Promocion promocion, Producto producto, BigDecimal cantidadRequerida) {
        Objects.requireNonNull(promocion, "La promoción es obligatoria");
        Objects.requireNonNull(producto, "El producto es obligatorio");
        if (cantidadRequerida == null || cantidadRequerida.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad requerida debe ser mayor a cero");
        }
        this.id = new PromocionProductoId(promocion.getId(), producto.getId());
        this.promocion = promocion;
        this.producto = producto;
        this.cantidadRequerida = cantidadRequerida.setScale(3, RoundingMode.HALF_UP);
    }
}