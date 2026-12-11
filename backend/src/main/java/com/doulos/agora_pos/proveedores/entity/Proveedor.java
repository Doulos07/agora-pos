package com.doulos.agora_pos.proveedores.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "proveedores")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "razon_social", nullable = false)
    private String razonSocial;

    @Column(name = "nombre_fantasia")
    private String nombreFantasia;

    @Column(unique = true, length = 20)
    private String cuit;

    @Column(nullable = false, length = 50)
    private String telefono;

    @Column(name = "telefono_opcional", length = 50)
    private String telefonoOpcional;

    @Builder.Default
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo =  BigDecimal.ZERO.setScale(2);

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

}
