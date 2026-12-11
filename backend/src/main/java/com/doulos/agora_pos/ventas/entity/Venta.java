package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.ventas.entity.enums.EstadoOperacion;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "ventas")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sesion_caja_id", nullable = false)
    private SesionCaja sesionCaja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal;

    @Builder.Default
    @Column(name = "descuento_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotalDescuento = BigDecimal.valueOf(0.00);

    @Builder.Default
    @Column(name = "recargo_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal recargoTotal = BigDecimal.valueOf(0.00);

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoOperacion estado = EstadoOperacion.CONFIRMADA;

    @Builder.Default
    @Column(nullable = false)
    private OffsetDateTime fecha = OffsetDateTime.now(ZoneOffset.UTC);

    @Column(name = "anulada_en")
    private OffsetDateTime anuladaEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulada_por_usuario_id")
    private Usuario anuladaPorUsuario;

    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;
}
