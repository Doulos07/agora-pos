package com.doulos.agora_pos.catalogo.entity.promocion;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Getter
@EqualsAndHashCode
public class PromocionProductoId implements Serializable {

    @Column(name = "promocion_id")
    private Long promocionId;

    @Column(name = "producto_id")
    private Long productoId;
}