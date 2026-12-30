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
@DiscriminatorValue("LLEVA_PAGA")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromocionLlevaPaga extends Promocion {

    public PromocionLlevaPaga(
            String nombre, Integer cantidadRequerida, Integer cantidadPaga,
            Categoria categoria, Rubro rubro, OffsetDateTime fechaInicio, OffsetDateTime fechaFin
    ) {
        super(TipoPromocion.LLEVA_PAGA, nombre, categoria, rubro, fechaInicio, fechaFin);
        if (cantidadRequerida == null || cantidadRequerida <= 1) {
            throw new IllegalArgumentException("LLEVA_PAGA requiere cantidadRequerida > 1");
        }
        if (cantidadPaga == null || cantidadPaga <= 0 || cantidadPaga >= cantidadRequerida) {
            throw new IllegalArgumentException("cantidadPaga debe ser > 0 y menor a cantidadRequerida");
        }
        this.cantidadRequerida = cantidadRequerida;
        this.cantidadPaga = cantidadPaga;
    }

    public void actualizarRegla(Integer cantidadRequerida, Integer cantidadPaga) {
        if (cantidadRequerida == null || cantidadRequerida <= 1) {
            throw new IllegalArgumentException("LLEVA_PAGA requiere cantidadRequerida > 1");
        }
        if (cantidadPaga == null || cantidadPaga <= 0 || cantidadPaga >= cantidadRequerida) {
            throw new IllegalArgumentException("cantidadPaga debe ser > 0 y menor a cantidadRequerida");
        }
        this.cantidadRequerida = cantidadRequerida;
        this.cantidadPaga = cantidadPaga;
    }

    @Override
    public BigDecimal calcularDescuento(BigDecimal precioUnitario, BigDecimal cantidad) {
        // Calcula cuántos bloques completos (ej. 3x2) entran en la cantidad vendida
        BigDecimal grupos = cantidad.divideToIntegralValue(BigDecimal.valueOf(this.cantidadRequerida));
        if (grupos.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal unidadesGratis = grupos.multiply(BigDecimal.valueOf(this.cantidadRequerida - this.cantidadPaga));
        return precioUnitario.multiply(unidadesGratis).setScale(2, RoundingMode.HALF_UP);
    }
}