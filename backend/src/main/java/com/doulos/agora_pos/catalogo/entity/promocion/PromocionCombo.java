package com.doulos.agora_pos.catalogo.entity.promocion;

import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

@Entity
@DiscriminatorValue("COMBO")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromocionCombo extends Promocion {

    public PromocionCombo(
            String nombre, BigDecimal precioPromocional,
            OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        // RN-PRO-05: COMBO nunca lleva categoría ni rubro
        super(TipoPromocion.COMBO, nombre, null, null, fechaInicio, fechaFin);
        if (precioPromocional == null || precioPromocional.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio promocional del combo debe ser mayor a cero");
        }
        this.precioPromocional = precioPromocional.setScale(2, RoundingMode.HALF_UP);
    }

    public void actualizarRegla(BigDecimal precioPromocional) {
        if (precioPromocional == null || precioPromocional.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio promocional del combo debe ser mayor a cero");
        }
        this.precioPromocional = precioPromocional.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calcularDescuento(BigDecimal precioUnitario, BigDecimal cantidad) {
        // Los combos se evalúan sobre el conjunto de productos del carrito
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularDescuentoCombo(BigDecimal sumaNormalPorCombo, int cantidadCombos) {
        if (cantidadCombos <= 0 || sumaNormalPorCombo == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal ahorroUnitario = sumaNormalPorCombo.subtract(this.precioPromocional);
        if (ahorroUnitario.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return ahorroUnitario.multiply(BigDecimal.valueOf(cantidadCombos)).setScale(2, RoundingMode.HALF_UP);
    }
}