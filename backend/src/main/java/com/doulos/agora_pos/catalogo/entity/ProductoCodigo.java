package com.doulos.agora_pos.catalogo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "producto_codigos")
@Builder
@AllArgsConstructor
@NoArgsConstructor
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
}
