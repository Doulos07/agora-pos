package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.ventas.entity.enums.EstadoOperacion;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "compras")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "nro_comprobante", length = 100)
    private String nroComprobante;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoOperacion estado = EstadoOperacion.CONFIRMADA; // Comparitdo con Ventas

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_pago", nullable = false)
    private EstadoPago estadoPago = EstadoPago.PENDIENTE;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "anulada_en", nullable = false, updatable = false)
    private OffsetDateTime anuladaEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulada_por_usuario_id")
    private Usuario usuarioCancelo;

    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;
}