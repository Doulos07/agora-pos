package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.ventas.entity.enums.MotivoDevolucionCategoria;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "devoluciones")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Devolucion implements Contabilizable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sesion_caja_id", nullable = false)
    private SesionCaja sesionCaja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medio_pago_id", nullable = false)
    private MedioPago medioPago;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_categoria", nullable = false, length = 40)
    private MotivoDevolucionCategoria motivoCategoria = MotivoDevolucionCategoria.OTRO;

    @Column(nullable = false)
    private String motivo;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @OneToMany(mappedBy = "devolucion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DevolucionItem> items = new ArrayList<>();

    public Devolucion(
            UUID idempotencyKey, Venta venta, SesionCaja sesionCaja,
            Usuario usuario, MedioPago medioPago, String motivo
    ) {
        this(idempotencyKey, venta, sesionCaja, usuario, medioPago, MotivoDevolucionCategoria.OTRO, motivo);
    }

    public Devolucion(
            UUID idempotencyKey, Venta venta, SesionCaja sesionCaja,
            Usuario usuario, MedioPago medioPago,
            MotivoDevolucionCategoria motivoCategoria, String motivo
    ) {
        Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        Objects.requireNonNull(venta, "La venta es obligatoria");
        Objects.requireNonNull(sesionCaja, "La sesión de caja es obligatoria");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        Objects.requireNonNull(medioPago, "El medio de pago es obligatorio");

        if (venta.getEstado() != EstadoOperacion.CONFIRMADA) {
            throw BusinessException.conflict("Solo se pueden registrar devoluciones sobre ventas CONFIRMADAS");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("El motivo de la devolución es obligatorio");
        }
        if (medioPago.isEsCuentaCorriente() && venta.getCliente() == null) {
            throw BusinessException.unprocessable("Para reintegrar en cuenta corriente la venta debe tener un cliente");
        }

        this.idempotencyKey = idempotencyKey;
        this.venta = venta;
        this.sesionCaja = sesionCaja;
        this.usuario = usuario;
        this.medioPago = medioPago;
        this.motivoCategoria = (motivoCategoria != null) ? motivoCategoria : MotivoDevolucionCategoria.OTRO;
        this.motivo = motivo;
    }

    public DevolucionItem agregarItem(
            VentaItem ventaItem, BigDecimal cantidad, BigDecimal cantidadYaDevuelta,
            BigDecimal montoYaDevuelto, boolean reingresaStock
    ) {
        if (!ventaItem.getVenta().getId().equals(this.venta.getId())) {
            throw BusinessException.unprocessable("El ítem #" + ventaItem.getId() + " no pertenece a la venta");
        }
        boolean duplicado = this.items.stream()
                .anyMatch(i -> i.getVentaItem().getId().equals(ventaItem.getId()));
        if (duplicado) {
            throw BusinessException.unprocessable("Ítem duplicado en la devolución: " + ventaItem.getId());
        }

        // RN-VEN-04: la suma devuelta no puede superar lo vendido originalmente
        BigDecimal disponible = ventaItem.getCantidad().subtract(cantidadYaDevuelta);
        if (cantidad.compareTo(disponible) > 0) {
            throw BusinessException.unprocessable(
                    "La cantidad a devolver (" + cantidad + ") supera el máximo devolvible ("
                            + disponible + ") para '" + ventaItem.getDescripcion() + "'"
            );
        }

        BigDecimal montoResidualBase = (cantidad.compareTo(disponible) == 0) ? montoYaDevuelto : null;
        DevolucionItem item = new DevolucionItem(this, ventaItem, cantidad, montoResidualBase, reingresaStock);
        this.items.add(item);
        return item;
    }

    public void calcularYValidarTotal() {
        if (this.items.isEmpty()) {
            throw BusinessException.unprocessable("La devolución debe tener al menos un ítem");
        }
        BigDecimal suma = this.items.stream()
                .map(DevolucionItem::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (suma.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.unprocessable("El total de la devolución debe ser mayor a cero");
        }
        this.total = suma;
    }

    @Override
    public TipoOrigenAsiento tipoOrigen() {
        return TipoOrigenAsiento.DEVOLUCION;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return "Devolución #" + this.id + " (Venta #" + this.venta.getId() + ")";
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        List<PartidaContable> partidas = new ArrayList<>();

        CuentaContable cuentaReintegro = this.medioPago.isEsCuentaCorriente()
                ? resolutor.resolver(ConceptoContable.DEUDORES)
                : this.medioPago.resolverCuentaFondo(this.sesionCaja).orElseThrow().getCuentaContable();

        partidas.add(PartidaContable.debe(resolutor.resolver(ConceptoContable.VENTAS), this.total));
        partidas.add(PartidaContable.haber(cuentaReintegro, this.total));

        // RN-VEN-05: solo revierte CMV de los ítems que efectivamente reingresan a stock
        BigDecimal cmvReversible = this.items.stream()
                .map(DevolucionItem::calcularCmvReversible)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (cmvReversible.compareTo(BigDecimal.ZERO) > 0) {
            partidas.add(PartidaContable.debe(resolutor.resolver(ConceptoContable.MERCADERIAS), cmvReversible));
            partidas.add(PartidaContable.haber(resolutor.resolver(ConceptoContable.CMV), cmvReversible));
        }

        return partidas;
    }
}