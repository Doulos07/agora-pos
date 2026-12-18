package com.doulos.agora_pos.compras.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "compras")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Compra implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "nro_comprobante", length = 100)
    private String nroComprobante;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoOperacion estado = EstadoOperacion.CONFIRMADA;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_pago", nullable = false)
    private EstadoPago estadoPago = EstadoPago.PENDIENTE;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @Column(name = "anulada_en")
    private OffsetDateTime anuladaEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anulada_por_usuario_id")
    private Usuario anuladaPorUsuario;

    @Column(name = "motivo_anulacion")
    private String motivoAnulacion;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CompraItem> items = new ArrayList<>();

    public static Compra iniciar(UUID idempotencyKey, Proveedor proveedor, Usuario usuario, String nroComprobante) {
        Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        Objects.requireNonNull(proveedor, "El proveedor es obligatorio");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        proveedor.validarActivo();

        Compra compra = new Compra();
        compra.idempotencyKey = idempotencyKey;
        compra.proveedor = proveedor;
        compra.usuario = usuario;
        compra.nroComprobante = (nroComprobante == null || nroComprobante.isBlank()) ? null : nroComprobante.trim();
        return compra;
    }

    public CompraItem agregarItem(
            Producto producto, BigDecimal cantidadBultos, Integer unidadesPorBulto, BigDecimal costoUnitario
    ) {
        CompraItem item = CompraItem.crear(this, producto, cantidadBultos, unidadesPorBulto, costoUnitario);
        this.items.add(item);
        return item;
    }

    public void calcularYValidarTotal() {
        if (this.items.isEmpty()) {
            throw new IllegalArgumentException("La compra debe tener al menos un ítem");
        }
        BigDecimal suma = this.items.stream()
                .map(CompraItem::calcularSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (suma.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.unprocessable("El total de la compra debe ser mayor a cero");
        }
        this.total = suma;
    }

    // RN-COM-02: valida tope de pago y transiciona estadoPago automáticamente
    public void aplicarPago(BigDecimal pagadoPrevio, BigDecimal montoNuevo) {
        if (this.estado != EstadoOperacion.CONFIRMADA) {
            throw BusinessException.conflict("No se puede registrar un pago sobre una compra anulada");
        }
        if (this.estadoPago == EstadoPago.PAGADO) {
            throw BusinessException.conflict("La compra #" + this.id + " ya se encuentra pagada");
        }

        BigDecimal pendiente = this.total.subtract(pagadoPrevio).setScale(2, RoundingMode.HALF_UP);
        if (montoNuevo.compareTo(pendiente) > 0) {
            throw BusinessException.unprocessable(
                    "El pago ($" + montoNuevo + ") supera el saldo pendiente de la compra ($" + pendiente + ")"
            );
        }

        BigDecimal nuevoAcumulado = pagadoPrevio.add(montoNuevo).setScale(2, RoundingMode.HALF_UP);
        this.estadoPago = (nuevoAcumulado.compareTo(this.total) == 0) ? EstadoPago.PAGADO : EstadoPago.PARCIAL;
    }

    // RN-COM-04: solo se anula una compra CONFIRMADA y en estado PENDIENTE
    public void anular(Usuario usuarioAnulacion, String motivo) {
        if (this.estado != EstadoOperacion.CONFIRMADA) {
            throw BusinessException.conflict("La compra #" + this.id + " ya se encuentra anulada");
        }
        if (this.estadoPago != EstadoPago.PENDIENTE) {
            throw BusinessException.conflict("No se puede anular una compra que ya registra pagos");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de anulación es obligatorio");
        }

        this.estado = EstadoOperacion.ANULADA;
        this.anuladaEn = OffsetDateTime.now(ZoneOffset.UTC);
        this.anuladaPorUsuario = Objects.requireNonNull(usuarioAnulacion, "El usuario es obligatorio");
        this.motivoAnulacion = motivo.trim();
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.COMPRA;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        String comp = (this.nroComprobante != null) ? " (" + this.nroComprobante + ")" : "";
        return "Compra #" + this.id + comp + " - " + this.proveedor.getRazonSocial();
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        CuentaContable mercaderias = resolutor.resolver(ConceptoContable.MERCADERIAS);
        CuentaContable proveedores = resolutor.resolver(ConceptoContable.PROVEEDORES);
        return List.of(
                PartidaContable.debe(mercaderias, this.total),
                PartidaContable.haber(proveedores, this.total)
        );
    }
}