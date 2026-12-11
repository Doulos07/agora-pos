package com.doulos.agora_pos.catalogo.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rubros")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Rubro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;
}
