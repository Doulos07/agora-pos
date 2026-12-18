package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.domain.DescuentoAplicado;
import com.doulos.agora_pos.catalogo.domain.ItemEvaluacionPromocion;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.promocion.PromocionCombo;
import com.doulos.agora_pos.catalogo.entity.promocion.PromocionProducto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

class EvaluadorPromociones {

    Map<Integer, DescuentoAplicado> evaluar(List<ItemEvaluacionPromocion> items, List<Promocion> vigentes) {
        Map<Integer, DescuentoAplicado> resultado = new HashMap<>();
        if (items == null || items.isEmpty() || vigentes == null || vigentes.isEmpty()) {
            return resultado;
        }

        List<Promocion> individuales = vigentes.stream()
                .filter(p -> !(p instanceof PromocionCombo))
                .toList();

        // 1. Elige la promoción individual de mayor ahorro por cada ítem con producto
        for (ItemEvaluacionPromocion item : items) {
            if (item.producto() == null) {
                continue;
            }
            evaluarMejorIndividual(item, individuales).ifPresent(d -> resultado.put(item.indice(), d));
        }

        // 2. Evalúa combos y reemplaza individuales solo si el combo genera mayor ahorro total
        List<PromocionCombo> combos = vigentes.stream()
                .filter(PromocionCombo.class::isInstance)
                .map(PromocionCombo.class::cast)
                .toList();

        aplicarMejoresCombos(items, combos, resultado);
        return resultado;
    }

    private Optional<DescuentoAplicado> evaluarMejorIndividual(ItemEvaluacionPromocion item, List<Promocion> promos) {
        DescuentoAplicado mejor = null;
        for (Promocion promo : promos) {
            if (!aplicaAProducto(promo, item.producto())) {
                continue;
            }
            BigDecimal descuento = promo.calcularDescuento(item.precioUnitario(), item.cantidad());
            if (descuento.compareTo(BigDecimal.ZERO) > 0
                    && (mejor == null || descuento.compareTo(mejor.descuentoMonto()) > 0)) {
                mejor = new DescuentoAplicado(promo, descuento);
            }
        }
        return Optional.ofNullable(mejor);
    }

    private boolean aplicaAProducto(Promocion promo, Producto producto) {
        if (promo.getCategoria() != null) {
            return promo.getCategoria().getId().equals(producto.getCategoria().getId());
        }
        if (promo.getRubro() != null) {
            return promo.getRubro().getId().equals(producto.getRubro().getId());
        }
        return promo.getProductos().stream()
                .anyMatch(pp -> pp.getProducto().getId().equals(producto.getId()));
    }

    private void aplicarMejoresCombos(
            List<ItemEvaluacionPromocion> items,
            List<PromocionCombo> combos,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        // Indexa el primer ítem de cada producto presente en el carrito
        Map<Long, ItemEvaluacionPromocion> itemPorProducto = new LinkedHashMap<>();
        for (ItemEvaluacionPromocion item : items) {
            if (item.producto() != null) {
                itemPorProducto.putIfAbsent(item.producto().getId(), item);
            }
        }

        Set<Integer> indicesEnCombo = new HashSet<>();

        for (PromocionCombo combo : combos) {
            List<PromocionProducto> requisitos = combo.getProductos();
            if (requisitos.size() < 2) {
                continue;
            }

            // Verifica que estén todos los productos y sin solaparse con otro combo ya aplicado
            int cantidadCombos = Integer.MAX_VALUE;
            BigDecimal sumaNormalPorCombo = BigDecimal.ZERO;
            BigDecimal ahorroIndividualActual = BigDecimal.ZERO;
            List<ItemEvaluacionPromocion> participantes = new ArrayList<>();
            Map<Integer, BigDecimal> brutoPorIndice = new LinkedHashMap<>();

            boolean completo = true;
            for (PromocionProducto req : requisitos) {
                ItemEvaluacionPromocion item = itemPorProducto.get(req.getProducto().getId());
                if (item == null || indicesEnCombo.contains(item.indice())) {
                    completo = false;
                    break;
                }
                int posibles = item.cantidad().divideToIntegralValue(req.getCantidadRequerida()).intValue();
                if (posibles <= 0) {
                    completo = false;
                    break;
                }
                cantidadCombos = Math.min(cantidadCombos, posibles);
                BigDecimal importeReq = item.precioUnitario().multiply(req.getCantidadRequerida());
                sumaNormalPorCombo = sumaNormalPorCombo.add(importeReq);
                participantes.add(item);
                brutoPorIndice.put(item.indice(), importeReq);

                DescuentoAplicado previo = resultado.get(item.indice());
                if (previo != null) {
                    ahorroIndividualActual = ahorroIndividualActual.add(previo.descuentoMonto());
                }
            }

            if (!completo || cantidadCombos <= 0) {
                continue;
            }

            BigDecimal ahorroCombo = combo.calcularDescuentoCombo(
                    sumaNormalPorCombo.setScale(2, RoundingMode.HALF_UP),
                    cantidadCombos
            );

            // Solo aplica el combo si supera a la suma de descuentos individuales (RN-PRO-03)
            if (ahorroCombo.compareTo(ahorroIndividualActual) <= 0) {
                continue;
            }

            prorratearCombo(combo, participantes, brutoPorIndice, sumaNormalPorCombo, ahorroCombo, resultado);
            participantes.forEach(p -> indicesEnCombo.add(p.indice()));
        }
    }

    private void prorratearCombo(
            PromocionCombo combo,
            List<ItemEvaluacionPromocion> participantes,
            Map<Integer, BigDecimal> brutoPorIndice,
            BigDecimal sumaNormalPorCombo,
            BigDecimal ahorroTotal,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        BigDecimal acumulado = BigDecimal.ZERO;
        for (int i = 0; i < participantes.size(); i++) {
            ItemEvaluacionPromocion item = participantes.get(i);
            BigDecimal descuentoLinea;
            if (i == participantes.size() - 1) {
                // Absorbe la diferencia de centavos en la última línea del combo
                descuentoLinea = ahorroTotal.subtract(acumulado);
            } else {
                BigDecimal proporcion = brutoPorIndice.get(item.indice())
                        .divide(sumaNormalPorCombo, 6, RoundingMode.HALF_UP);
                descuentoLinea = ahorroTotal.multiply(proporcion).setScale(2, RoundingMode.HALF_UP);
                acumulado = acumulado.add(descuentoLinea);
            }
            resultado.put(item.indice(), new DescuentoAplicado(combo, descuentoLinea));
        }
    }
}