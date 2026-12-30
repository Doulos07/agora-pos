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
@DiscriminatorValue("PRECIO_CANTIDAD")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromocionPrecioCantidad extends Promocion {

    public PromocionPrecioCantidad(
            String nombre, Integer cantidadRequerida, BigDecimal precioPromocional,
            Categoria categoria, Rubro rubro, OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        super(TipoPromocion.PRECIO_CANTIDAD, nombre, categoria, rubro, fechaInicio, fechaFin);
        if (cantidadRequerida == null || cantidadRequerida <= 1) {
            throw new IllegalArgumentException("PRECIO_CANTIDAD requiere cantidadRequerida > 1");
        }
        if (precioPromocional == null || precioPromocional.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio promocional debe ser mayor a cero");
        }
        this.cantidadRequerida = cantidadRequerida;
        this.precioPromocional = precioPromocional.setScale(2, RoundingMode.HALF_UP);
    }

    public void actualizarRegla(Integer cantidadRequerida, BigDecimal precioPromocional) {
        if (cantidadRequerida == null || cantidadRequerida <= 1) {
            throw new IllegalArgumentException("PRECIO_CANTIDAD requiere cantidadRequerida > 1");
        }
        if (precioPromocional == null || precioPromocional.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio promocional debe ser mayor a cero");
        }
        this.cantidadRequerida = cantidadRequerida;
        this.precioPromocional = precioPromocional.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calcularDescuento(BigDecimal precioUnitario, BigDecimal cantidad) {
        BigDecimal grupos = cantidad.divideToIntegralValue(BigDecimal.valueOf(this.cantidadRequerida));
        if (grupos.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal normalPorGrupo = precioUnitario.multiply(BigDecimal.valueOf(this.cantidadRequerida));
        BigDecimal ahorroPorGrupo = normalPorGrupo.subtract(this.precioPromocional);
        if (ahorroPorGrupo.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return ahorroPorGrupo.multiply(grupos).setScale(2, RoundingMode.HALF_UP);
    }
}