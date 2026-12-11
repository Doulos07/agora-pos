package com.doulos.agora_pos.catalogo.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "promocion_productos")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class PromocionProducto {

    @Id
    @Column(name = "promocion_id", nullable = false)
    private Long promocionId;

    @Id
    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(name = "cantidad_requerida", precision = 14, scale = 3)
    private BigDecimal cantidadRequerida =  BigDecimal.valueOf(1.000);


}
