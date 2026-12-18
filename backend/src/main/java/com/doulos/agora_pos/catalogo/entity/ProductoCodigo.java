package com.doulos.agora_pos.catalogo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "producto_codigos")
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
public class ProductoCodigo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false, unique = true, length = 50)
    private String codigo;

    @Builder.Default
    @Column(name = "unidades_por_bulto", nullable = false)
    private Integer unidadesPorBulto = 1;

    @Column(name = "precio_especial", precision = 14, scale = 2)
    private BigDecimal precioEspecial;

    public BigDecimal calcularPrecioPresentacion() {
        if (this.precioEspecial != null && this.precioEspecial.compareTo(BigDecimal.ZERO) > 0) {
            return this.precioEspecial.setScale(2, RoundingMode.HALF_UP);
        }
        return this.producto.getPrecioVenta()
                .multiply(BigDecimal.valueOf(this.unidadesPorBulto))
                .setScale(2, RoundingMode.HALF_UP);
    }
}