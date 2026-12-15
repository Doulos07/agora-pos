package com.doulos.agora_pos.catalogo.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "historial_precios")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class HistorialPrecio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "precio_compra_anterior", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompraAnterior;

    @Column(name = "precio_compra_nuevo", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioCompraNuevo;

    @Column(name = "precio_venta_nuevo", nullable = false, precision = 14, scale = 2)
    private BigDecimal  precioVentaNuevo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

}
