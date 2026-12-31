package com.doulos.agora_pos.pedidos.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.pedidos.entity.enums.EstadoPedido;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "pedidos")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoPedido estado;

    @Column(length = 1000)
    private String nota;

    @Column(name = "venta_id")
    private Long ventaId;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;

    @Column(name = "fecha_entrega")
    private OffsetDateTime fechaEntrega;

    @Column(name = "fecha_cancelacion")
    private OffsetDateTime fechaCancelacion;

    @Column(name = "motivo_cancelacion", length = 500)
    private String motivoCancelacion;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<PedidoItem> items = new ArrayList<>();

    public static Pedido crear(UUID idempotencyKey, Cliente cliente, Usuario usuario, String nota) {
        Pedido p = new Pedido();
        p.idempotencyKey = idempotencyKey;
        p.cliente = cliente;
        p.usuario = usuario;
        p.estado = EstadoPedido.PENDIENTE;
        p.nota = (nota != null && !nota.isBlank()) ? nota.trim() : null;
        return p;
    }

    public void agregarItem(Producto producto, BigDecimal cantidad) {
        this.items.add(new PedidoItem(this, producto, cantidad));
    }

    public boolean estaActivoParaEntrega() {
        return this.estado == EstadoPedido.PENDIENTE || this.estado == EstadoPedido.LISTO;
    }

    public void marcarListo() {
        if (this.estado != EstadoPedido.PENDIENTE) {
            throw BusinessException.conflict(
                    "Solo un pedido PENDIENTE puede marcarse como LISTO (estado actual: " + this.estado + ")"
            );
        }
        this.estado = EstadoPedido.LISTO;
    }

    public void marcarEntregado(Long ventaId) {
        if (!estaActivoParaEntrega()) {
            throw BusinessException.conflict(
                    "El pedido no se puede entregar porque su estado actual es " + this.estado
            );
        }
        this.estado = EstadoPedido.ENTREGADO;
        this.ventaId = ventaId;
        this.fechaEntrega = OffsetDateTime.now();
    }

    public void cancelar(String motivo) {
        if (!estaActivoParaEntrega()) {
            throw BusinessException.conflict(
                    "El pedido no se puede cancelar porque su estado actual es " + this.estado
            );
        }
        this.estado = EstadoPedido.CANCELADO;
        this.fechaCancelacion = OffsetDateTime.now();
        this.motivoCancelacion = (motivo != null && !motivo.isBlank()) ? motivo.trim() : null;
    }
}
