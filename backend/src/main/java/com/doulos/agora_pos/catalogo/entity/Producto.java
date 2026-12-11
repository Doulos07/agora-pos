package com.doulos.agora_pos.catalogo.entity;

import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
@Builder
@AllArgsConstructor
@NoArgsConstructor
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
    private UnidadMedida unidadMedida = UnidadMedida.UNIDAD;

    @Column(name = "precio_venta", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioVenta;

    @Column(name = "precio_compra", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompra;

    @Builder.Default
    @Column(name = "controla_stock", nullable = false)
    private boolean controlaStock = true;

    @Builder.Default
    @Column(name = "stock_actual", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockActual =  BigDecimal.ZERO.setScale(3);

    @Column(name = "stock_minimo", nullable = false, precision = 14, scale = 3)
    private BigDecimal stockMinimo = BigDecimal.ZERO.setScale(3);

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;
}