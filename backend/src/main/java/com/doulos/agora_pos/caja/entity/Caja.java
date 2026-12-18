package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "cajas")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Caja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100, unique = true)
    private String nombre;

    private String ubicacion;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "cuenta_fondo_id",
            nullable = false
    )
    private CuentaFondo cuentaFondo;

    public void validarOperable() {
        if (!this.activo) {
            throw new IllegalStateException("La caja '" + this.nombre + "' está inactiva");
        }
        this.cuentaFondo.validarOperable();
    }

    public void activar() {
        if (!this.cuentaFondo.isActivo()) {
            throw new IllegalStateException("No se puede activar la caja porque su cuenta de fondo está inactiva");
        }
        this.activo = true;
    }

    public void desactivar() {
        this.activo = false;
    }
}
