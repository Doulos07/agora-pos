package com.doulos.agora_pos.catalogo.entity.promocion;

import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "promociones")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING, length = 30)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public abstract class Promocion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    // Solo lectura; el discriminador lo escribe Hibernate vía @DiscriminatorValue
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", insertable = false, updatable = false)
    private TipoPromocion tipo;

    @Column(name = "porcentaje_descuento", precision = 5, scale = 2)
    protected BigDecimal porcentajeDescuento;

    @Column(name = "cantidad_requerida")
    protected Integer cantidadRequerida;

    @Column(name = "cantidad_paga")
    protected Integer cantidadPaga;

    @Column(name = "precio_promocional", precision = 14, scale = 2)
    protected BigDecimal precioPromocional;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    protected Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rubro_id")
    protected Rubro rubro;

    @Column(name = "fecha_inicio", nullable = false)
    private OffsetDateTime fechaInicio;

    @Column(name = "fecha_fin")
    private OffsetDateTime fechaFin;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "promocion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PromocionProducto> productos = new ArrayList<>();

    protected Promocion(
            TipoPromocion tipo, String nombre, Categoria categoria, Rubro rubro,
            OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la promoción es obligatorio");
        }
        // RN-PRO-05: nunca categoría y rubro al mismo tiempo
        if (categoria != null && rubro != null) {
            throw new IllegalArgumentException("Una promoción no puede aplicar a categoría y rubro a la vez");
        }
        OffsetDateTime inicio = (fechaInicio != null) ? fechaInicio : OffsetDateTime.now(ZoneOffset.UTC);
        if (fechaFin != null && !fechaFin.isAfter(inicio)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la fecha de inicio");
        }
        this.tipo = Objects.requireNonNull(tipo, "El tipo de promoción es obligatorio");
        this.nombre = nombre.trim();
        this.categoria = categoria;
        this.rubro = rubro;
        this.fechaInicio = inicio;
        this.fechaFin = fechaFin;
    }

    // RN-PRO-01: vigente si está activa y dentro de [fechaInicio, fechaFin] inclusive
    public boolean estaVigente(OffsetDateTime ahora) {
        Objects.requireNonNull(ahora, "La fecha de evaluación es obligatoria");
        if (!this.activo || ahora.isBefore(this.fechaInicio)) {
            return false;
        }
        return this.fechaFin == null || !ahora.isAfter(this.fechaFin);
    }

    public void actualizarDatosBase(
            String nombre, Categoria categoria, Rubro rubro,
            OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la promoción es obligatorio");
        }
        if (categoria != null && rubro != null) {
            throw new IllegalArgumentException("Una promoción no puede aplicar a categoría y rubro a la vez");
        }
        OffsetDateTime inicio = (fechaInicio != null) ? fechaInicio : this.fechaInicio;
        if (fechaFin != null && !fechaFin.isAfter(inicio)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la fecha de inicio");
        }
        this.nombre = nombre.trim();
        this.categoria = categoria;
        this.rubro = rubro;
        this.fechaInicio = inicio;
        this.fechaFin = fechaFin;
    }

    public void limpiarProductos() {
        this.productos.clear();
    }

    public void agregarProducto(Producto producto, BigDecimal cantidadRequerida) {
        this.productos.add(new PromocionProducto(this, producto, cantidadRequerida));
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public abstract BigDecimal calcularDescuento(BigDecimal precioUnitario, BigDecimal cantidad);
}