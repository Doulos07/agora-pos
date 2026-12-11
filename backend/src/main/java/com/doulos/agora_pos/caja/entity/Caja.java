package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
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

    @Builder.Default
    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn =  OffsetDateTime.now(ZoneOffset.UTC);

    @Builder.Default
    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn = OffsetDateTime.now(ZoneOffset.UTC);


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "cuenta_fondo_id",
            nullable = false
    )
    private CuentaFondo cuentaFondo;

}
