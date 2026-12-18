package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Entity
@Table(name = "asientos_contables")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class AsientoContable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String descripcion;

    // Referencias escalares por ID para respetar la jerarquía unidireccional de módulos
    @Column(name = "venta_id")
    private Long ventaId;

    @Column(name = "cobro_cliente_id")
    private Long cobroClienteId;

    @Column(name = "compra_id")
    private Long compraId;

    @Column(name = "compra_pago_id")
    private Long compraPagoId;

    @Column(name = "movimiento_fondo_id")
    private Long movimientoFondoId;

    @Column(name = "movimiento_stock_id")
    private Long movimientoStockId;

    @Column(name = "devolucion_id")
    private Long devolucionId;

    @Column(name = "sesion_caja_id")
    private Long sesionCajaId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversa_asiento_id", unique = true)
    private AsientoContable reversaAsiento;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @OneToMany(mappedBy = "asientoContable", cascade = CascadeType.ALL)
    private List<LineaAsiento> lineas = new ArrayList<>();

    public static AsientoContable crear(
            String descripcion,
            Usuario usuario,
            TipoOrigenAsiento origen,
            Long origenId,
            List<PartidaContable> partidas
    ) {
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción del asiento es obligatoria");
        }
        Objects.requireNonNull(usuario, "El usuario es obligatorio");
        Objects.requireNonNull(origen, "El tipo de origen es obligatorio");

        AsientoContable asiento = new AsientoContable();
        asiento.descripcion = descripcion.trim();
        asiento.usuario = usuario;
        asiento.asignarOrigen(origen, origenId);
        asiento.cargarYValidarPartidas(partidas);
        return asiento;
    }

    public AsientoContable crearReversa(Usuario usuarioReversa, String motivo) {
        if (this.reversaAsiento != null) {
            throw new IllegalStateException("No se puede revertir un contra-asiento");
        }
        List<PartidaContable> invertidas = this.lineas.stream()
                .map(l -> new PartidaContable(l.getCuentaContable(), l.getHaber(), l.getDebe()))
                .toList();

        AsientoContable reversa = crear("Reversa asiento #" + this.id + ": " + motivo, usuarioReversa, TipoOrigenAsiento.MANUAL, null, invertidas);
        reversa.reversaAsiento = this;
        return reversa;
    }

    private void asignarOrigen(TipoOrigenAsiento origen, Long origenId) {
        if (origen == TipoOrigenAsiento.MANUAL) {
            if (origenId != null) {
                throw new IllegalArgumentException("Un asiento manual no admite origenId");
            }
            return;
        }
        Objects.requireNonNull(origenId, "El origen " + origen + " requiere un ID de documento");

        switch (origen) {
            case VENTA -> this.ventaId = origenId;
            case COBRO_CLIENTE -> this.cobroClienteId = origenId;
            case COMPRA -> this.compraId = origenId;
            case COMPRA_PAGO -> this.compraPagoId = origenId;
            case MOVIMIENTO_FONDO -> this.movimientoFondoId = origenId;
            case MOVIMIENTO_STOCK -> this.movimientoStockId = origenId;
            case DEVOLUCION -> this.devolucionId = origenId;
            case SESION_CAJA -> this.sesionCajaId = origenId;
            default -> throw new IllegalStateException("Origen no soportado: " + origen);
        }
    }

    private void cargarYValidarPartidas(List<PartidaContable> partidas) {
        if (partidas == null || partidas.size() < 2) {
            throw new IllegalArgumentException("El asiento debe tener al menos dos líneas");
        }

        BigDecimal totalDebe = BigDecimal.ZERO;
        BigDecimal totalHaber = BigDecimal.ZERO;

        for (PartidaContable p : partidas) {
            LineaAsiento linea = LineaAsiento.builder()
                    .asientoContable(this)
                    .cuentaContable(p.cuenta())
                    .debe(p.debe())
                    .haber(p.haber())
                    .build();
            this.lineas.add(linea);
            totalDebe = totalDebe.add(p.debe());
            totalHaber = totalHaber.add(p.haber());
        }

        if (totalDebe.compareTo(totalHaber) != 0) {
            throw new IllegalArgumentException("El asiento está desbalanceado: debe=" + totalDebe + ", haber=" + totalHaber);
        }
    }

    public AsientoContable crearReversa(Usuario usuarioReversa, String motivo, Map<Long, CuentaContable> sustituciones) {
        if (this.reversaAsiento != null) {
            throw new IllegalStateException("No se puede revertir un contra-asiento");
        }
        Map<Long, CuentaContable> reemplazos = (sustituciones != null) ? sustituciones : Map.of();
        List<PartidaContable> invertidas = this.lineas.stream()
                .map(l -> {
                    CuentaContable cuenta = reemplazos.getOrDefault(l.getCuentaContable().getId(), l.getCuentaContable());
                    return new PartidaContable(cuenta, l.getHaber(), l.getDebe());
                })
                .toList();

        AsientoContable reversa = crear("Reversa asiento #" + this.id + ": " + motivo, usuarioReversa, TipoOrigenAsiento.MANUAL, null, invertidas);
        reversa.reversaAsiento = this;
        return reversa;
    }
}