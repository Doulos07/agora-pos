package com.doulos.agora_pos.contabilidad.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.clientes.entity.CobroCliente;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.entity.CompraPago;
import com.doulos.agora_pos.stock.entity.MovimientoStock;
import com.doulos.agora_pos.ventas.entity.Devolucion;
import com.doulos.agora_pos.ventas.entity.Venta;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "asientos_contables")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AsientoContable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id")
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cobro_cliente_id")
    private CobroCliente cobroCliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compra_id")
    private Compra compra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compra_pago_id")
    private CompraPago compraPago;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movimiento_fondo_id")
    private MovimientoFondo movimientoFondo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movimiento_stock_id")
    private MovimientoStock movimientoStock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucion_id")
    private Devolucion devolucion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sesion_caja_id")
    private SesionCaja sesionCaja;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversa_asiento_id", unique = true)
    private AsientoContable reversaAsiento;

    @CreationTimestamp
    @Column(nullable = false)
    private OffsetDateTime fecha;

    // Coincide con el campo asientoContable de LineaAsiento
    @Builder.Default
    @OneToMany(mappedBy = "asientoContable", cascade = CascadeType.ALL)
    private List<LineaAsiento> lineas = new ArrayList<>();
}