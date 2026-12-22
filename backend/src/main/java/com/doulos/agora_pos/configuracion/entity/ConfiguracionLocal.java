package com.doulos.agora_pos.configuracion.entity;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;

@Entity
@Table(name = "configuracion_local")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ConfiguracionLocal {

    @Id
    private Short id;

    @Column(name = "nombre_fantasia", nullable = false)
    private String nombreFantasia;

    @Column(name = "razon_social")
    private String razonSocial;

    @Column(length = 20)
    private String cuit;

    private String direccion;

    @Column(length = 50)
    private String telefono;

    @Builder.Default
    @Column(name = "zona_horaria", nullable = false, length = 50)
    private ZoneId zonaHoraria = ZoneId.of("America/Argentina/Buenos_Aires");

    @Column(name = "limite_credito_default", nullable = false, precision = 14, scale = 2)
    private BigDecimal limiteCreditoDefault;

    @Builder.Default
    @Column(name = "permite_stock_negativo", nullable = false)
    private boolean permiteStockNegativo = true;

    public void actualizarDatos(ConfiguracionLocalActualizarRequest dto) {
        this.nombreFantasia = dto.nombreFantasia();
        this.razonSocial = dto.razonSocial();
        this.cuit = dto.cuit();
        this.direccion = dto.direccion();
        this.telefono = dto.telefono();
        this.zonaHoraria = ZoneId.of(dto.zonaHoraria());
        this.limiteCreditoDefault = dto.limiteCreditoDefault().setScale(2, RoundingMode.HALF_UP);
        this.permiteStockNegativo = dto.permiteStockNegativo();
    }
}
