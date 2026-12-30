package com.doulos.agora_pos.catalogo.entity.promocion;

import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

@Entity
@DiscriminatorValue("PORCENTAJE")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromocionPorcentaje extends Promocion {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    public PromocionPorcentaje(
            String nombre, BigDecimal porcentajeDescuento, Categoria categoria, Rubro rubro,
            OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        super(TipoPromocion.PORCENTAJE, nombre, categoria, rubro, fechaInicio, fechaFin);
        if (porcentajeDescuento == null
                || porcentajeDescuento.compareTo(BigDecimal.ZERO) <= 0
                || porcentajeDescuento.compareTo(CIEN) > 0) {
            throw new IllegalArgumentException("El porcentaje de descuento debe estar entre 0 y 100");
        }
        this.porcentajeDescuento = porcentajeDescuento.setScale(2, RoundingMode.HALF_UP);
    }

    public void actualizarRegla(BigDecimal porcentajeDescuento) {
        if (porcentajeDescuento == null
                || porcentajeDescuento.compareTo(BigDecimal.ZERO) <= 0
                || porcentajeDescuento.compareTo(CIEN) > 0) {
            throw new IllegalArgumentException("El porcentaje de descuento debe estar entre 0 y 100");
        }
        this.porcentajeDescuento = porcentajeDescuento.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calcularDescuento(BigDecimal precioUnitario, BigDecimal cantidad) {
        BigDecimal bruto = precioUnitario.multiply(cantidad);
        return bruto.multiply(this.porcentajeDescuento).divide(CIEN, 2, RoundingMode.HALF_UP);
    }
}