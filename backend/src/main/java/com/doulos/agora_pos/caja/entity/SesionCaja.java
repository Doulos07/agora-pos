package com.doulos.agora_pos.caja.entity;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "sesiones_caja")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class SesionCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "monto_inicial", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoInicial;

    @Column(name = "efectivo_declarado", precision = 14, scale = 2)
    private BigDecimal efectivoDeclarado;

    @Column(name = "efectivo_esperado", precision = 14, scale = 2)
    private BigDecimal efectivoEsperado;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private EstadoCaja estado;

    @Column(name = "fecha_apertura", nullable = false)
    private OffsetDateTime fechaApertura =  OffsetDateTime.now(ZoneOffset.UTC);


    @Column(name = "fecha_cierre")
    private OffsetDateTime fechaCierre;

    // Relaciones

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caja_id",  nullable = false)
    private Caja caja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_apertura_id", nullable = false)
    private Usuario usuarioApertura;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_cierre_id")
    private Usuario usuarioCierre;

    // Métodos de Clase

}
