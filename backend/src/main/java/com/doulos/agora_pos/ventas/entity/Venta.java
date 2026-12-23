package com.doulos.agora_pos.ventas.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.contabilidad.domain.Contabilizable;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.ResolutorCuentas;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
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
import java.util.*;

@Entity
@Table(name = "ventas")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Venta implements Contabilizable {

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
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "descuento_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal descuentoTotal = BigDecimal.ZERO;

    @Column(name = "recargo_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal recargoTotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoOperacion estado = EstadoOperacion.CONFIRMADA;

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

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VentaPago> pagos = new ArrayList<>();

    public static Venta iniciar(UUID idempotencyKey, SesionCaja sesionCaja, Usuario usuario, Cliente cliente) {
        Objects.requireNonNull(idempotencyKey, "La clave de idempotencia es obligatoria");
        Objects.requireNonNull(sesionCaja, "La sesión de caja es obligatoria");
        Objects.requireNonNull(usuario, "El usuario es obligatorio");

        Venta venta = new Venta();
        venta.idempotencyKey = idempotencyKey;
        venta.sesionCaja = sesionCaja;
        venta.usuario = usuario;
        venta.cliente = cliente;
        return venta;
    }

    public VentaItem agregarItemProducto(
            Producto producto, ProductoCodigo productoCodigo, Rubro rubroSnapshot,
            BigDecimal cantidad, BigDecimal precioUnitario, Promocion promocion, BigDecimal descuentoMonto
    ) {
        VentaItem item = VentaItem.crearDeProducto(
                this, producto, productoCodigo, rubroSnapshot, cantidad, precioUnitario, promocion, descuentoMonto
        );
        this.items.add(item);
        return item;
    }

    public VentaItem agregarItemLibre(String descripcion, Rubro rubro, BigDecimal cantidad, BigDecimal precioUnitario) {
        VentaItem item = VentaItem.crearLibre(this, descripcion, rubro, cantidad, precioUnitario);
        this.items.add(item);
        return item;
    }

    public VentaPago agregarPago(MedioPago medioPago, BigDecimal montoBase, boolean omitirAjuste) {
        VentaPago pago = VentaPago.crear(this, medioPago, montoBase, omitirAjuste);
        this.pagos.add(pago);
        return pago;
    }

    // RN-VEN-01 y RN-VEN-06: valida cuadre exacto entre ítems y pagos
    public void calcularYValidarTotales() {
        if (this.items.isEmpty()) {
            throw BusinessException.unprocessable("La venta debe tener al menos un ítem");
        }
        if (this.pagos.isEmpty()) {
            throw BusinessException.unprocessable("La venta debe tener al menos un pago");
        }

        BigDecimal sumaItems = this.items.stream()
                .map(VentaItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (sumaItems.compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.unprocessable("El subtotal de la venta debe ser mayor a cero");
        }

        BigDecimal sumaBasePagos = this.pagos.stream()
                .map(VentaPago::getMontoBase)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (sumaBasePagos.compareTo(sumaItems) != 0) {
            throw BusinessException.unprocessable(
                    "Los pagos base ($" + sumaBasePagos + ") no cubren el subtotal del ticket ($" + sumaItems + ")"
            );
        }

        BigDecimal sumaDescuentos = this.pagos.stream()
                .map(VentaPago::getDescuento)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal sumaRecargos = this.pagos.stream()
                .map(VentaPago::getRecargo)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalCalculado = sumaItems.subtract(sumaDescuentos).add(sumaRecargos);
        BigDecimal sumaMontosPagos = this.pagos.stream()
                .map(VentaPago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (totalCalculado.compareTo(BigDecimal.ZERO) <= 0 || totalCalculado.compareTo(sumaMontosPagos) != 0) {
            throw BusinessException.unprocessable("El total de la venta no coincide con los pagos registrados");
        }

        this.subtotal = sumaItems;
        this.descuentoTotal = sumaDescuentos;
        this.recargoTotal = sumaRecargos;
        this.total = totalCalculado;
    }

    public BigDecimal calcularTotalCuentaCorriente() {
        return this.pagos.stream()
                .filter(p -> p.getMedioPago().isEsCuentaCorriente())
                .map(VentaPago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public boolean usaFondoCaja() {
        return this.pagos.stream().anyMatch(p -> p.getMedioPago().isUsaFondoCaja());
    }

    // RN-VEN-03: transición CONFIRMADA -> ANULADA
    public void anular(Usuario usuarioAnulacion, String motivo) {
        if (this.estado != EstadoOperacion.CONFIRMADA) {
            throw BusinessException.conflict("La venta #" + this.id + " ya se encuentra anulada");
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
        return TipoOrigenAsiento.VENTA;
    }

    @Override
    public Long origenId() {
        return this.id;
    }

    @Override
    public String descripcionAsiento() {
        return "Venta #" + this.id;
    }

    @Override
    public List<PartidaContable> generarPartidas(ResolutorCuentas resolutor) {
        List<PartidaContable> partidas = new ArrayList<>();
        CuentaContable cuentaDeudores = null;

        // Agrupa los cobros por cuenta contable para generar un asiento limpio
        Map<Long, CuentaContable> cuentasDebe = new LinkedHashMap<>();
        Map<Long, BigDecimal> montosDebe = new LinkedHashMap<>();

        for (VentaPago pago : this.pagos) {
            CuentaContable cuenta;
            if (pago.getMedioPago().isEsCuentaCorriente()) {
                if (cuentaDeudores == null) {
                    cuentaDeudores = resolutor.resolver(ConceptoContable.DEUDORES);
                }
                cuenta = cuentaDeudores;
            } else {
                CuentaFondo fondo = pago.getMedioPago().isUsaFondoCaja()
                        ? this.sesionCaja.getCaja().getCuentaFondo()
                        : pago.getMedioPago().getCuentaFondo();
                cuenta = fondo.getCuentaContable();
            }
            cuentasDebe.putIfAbsent(cuenta.getId(), cuenta);
            montosDebe.merge(cuenta.getId(), pago.getMonto(), BigDecimal::add);
        }

        for (Map.Entry<Long, BigDecimal> entry : montosDebe.entrySet()) {
            partidas.add(PartidaContable.debe(cuentasDebe.get(entry.getKey()), entry.getValue()));
        }

        if (this.descuentoTotal.compareTo(BigDecimal.ZERO) > 0) {
            partidas.add(PartidaContable.debe(resolutor.resolver(ConceptoContable.DESCUENTOS_OTORGADOS), this.descuentoTotal));
        }

        partidas.add(PartidaContable.haber(resolutor.resolver(ConceptoContable.VENTAS), this.subtotal));

        if (this.recargoTotal.compareTo(BigDecimal.ZERO) > 0) {
            partidas.add(PartidaContable.haber(resolutor.resolver(ConceptoContable.RECARGOS_FINANCIEROS), this.recargoTotal));
        }

        // RN-CON-09: registra CMV solo si el costo total de mercadería vendida es mayor a cero
        BigDecimal cmvTotal = this.items.stream()
                .map(VentaItem::calcularCmv)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (cmvTotal.compareTo(BigDecimal.ZERO) > 0) {
            partidas.add(PartidaContable.debe(resolutor.resolver(ConceptoContable.CMV), cmvTotal));
            partidas.add(PartidaContable.haber(resolutor.resolver(ConceptoContable.MERCADERIAS), cmvTotal));
        }

        return partidas;
    }

    public static Venta paraSimulacion() {
        return new Venta();
    }

    // CU-VEN-04: evalúa ítems y pagos con la misma matemática del cobro real (pagos opcionales)
    public void calcularTotalesSimulacion() {
        if (this.pagos.isEmpty()) {
            if (this.items.isEmpty()) {
                throw BusinessException.unprocessable("La venta debe tener al menos un ítem");
            }
            BigDecimal sumaItems = this.items.stream()
                    .map(VentaItem::getSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            if (sumaItems.compareTo(BigDecimal.ZERO) <= 0) {
                throw BusinessException.unprocessable("El subtotal de la venta debe ser mayor a cero");
            }
            this.subtotal = sumaItems;
            this.descuentoTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.recargoTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            this.total = sumaItems;
            return;
        }
        calcularYValidarTotales();
    }
}