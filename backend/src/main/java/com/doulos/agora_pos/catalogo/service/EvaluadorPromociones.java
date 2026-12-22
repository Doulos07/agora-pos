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

        // Agrupa todas las líneas de un mismo producto para evaluar cantidades sumadas
        Map<Long, List<ItemEvaluacionPromocion>> lineasPorProducto = new LinkedHashMap<>();
        for (ItemEvaluacionPromocion item : items) {
            if (item.producto() != null) {
                lineasPorProducto.computeIfAbsent(item.producto().getId(), k -> new ArrayList<>()).add(item);
            }
        }

        List<Promocion> individuales = vigentes.stream()
                .filter(p -> !(p instanceof PromocionCombo))
                .toList();

        // 1. Elige la mejor promo individual por producto y prorratea entre sus líneas
        for (List<ItemEvaluacionPromocion> lineas : lineasPorProducto.values()) {
            evaluarMejorIndividual(lineas, individuales)
                    .ifPresent(d -> prorratearEntreLineas(d.promocion(), lineas, d.descuentoMonto(), resultado));
        }

        // 2. Elige iterativamente el combo con mayor ganancia neta sin solapar productos
        List<PromocionCombo> combos = vigentes.stream()
                .filter(PromocionCombo.class::isInstance)
                .map(PromocionCombo.class::cast)
                .toList();

        aplicarMejoresCombos(lineasPorProducto, combos, resultado);
        return resultado;
    }

    private Optional<DescuentoAplicado> evaluarMejorIndividual(
            List<ItemEvaluacionPromocion> lineas, List<Promocion> promos
    ) {
        Producto producto = lineas.getFirst().producto();
        BigDecimal precioUnitario = lineas.getFirst().precioUnitario();
        BigDecimal cantidadTotal = lineas.stream()
                .map(ItemEvaluacionPromocion::cantidad)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        DescuentoAplicado mejor = null;
        for (Promocion promo : promos) {
            if (!aplicaAProducto(promo, producto)) {
                continue;
            }
            BigDecimal descuento = promo.calcularDescuento(precioUnitario, cantidadTotal);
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
            Map<Long, List<ItemEvaluacionPromocion>> lineasPorProducto,
            List<PromocionCombo> combos,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        Set<Long> productosEnCombo = new HashSet<>();

        while (true) {
            ComboCandidato mejor = null;
            for (PromocionCombo combo : combos) {
                ComboCandidato candidato = evaluarCombo(combo, lineasPorProducto, productosEnCombo, resultado);
                if (candidato != null && (mejor == null || candidato.gananciaNeta().compareTo(mejor.gananciaNeta()) > 0)) {
                    mejor = candidato;
                }
            }
            if (mejor == null) {
                break;
            }
            prorratearCombo(mejor, lineasPorProducto, resultado);
            productosEnCombo.addAll(mejor.importeReqPorProducto().keySet());
        }
    }

    private ComboCandidato evaluarCombo(
            PromocionCombo combo,
            Map<Long, List<ItemEvaluacionPromocion>> lineasPorProducto,
            Set<Long> productosEnCombo,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        List<PromocionProducto> requisitos = combo.getProductos();
        if (requisitos.size() < 2) {
            return null;
        }

        int cantidadCombos = Integer.MAX_VALUE;
        BigDecimal sumaNormalPorCombo = BigDecimal.ZERO;
        BigDecimal ahorroIndividualActual = BigDecimal.ZERO;
        Map<Long, BigDecimal> importeReqPorProducto = new LinkedHashMap<>();

        for (PromocionProducto req : requisitos) {
            Long prodId = req.getProducto().getId();
            List<ItemEvaluacionPromocion> lineas = lineasPorProducto.get(prodId);
            if (lineas == null || productosEnCombo.contains(prodId)) {
                return null;
            }

            BigDecimal cantidadTotal = lineas.stream()
                    .map(ItemEvaluacionPromocion::cantidad)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            int posibles = cantidadTotal.divideToIntegralValue(req.getCantidadRequerida()).intValue();
            if (posibles <= 0) {
                return null;
            }

            cantidadCombos = Math.min(cantidadCombos, posibles);
            BigDecimal importeReq = lineas.get(0).precioUnitario().multiply(req.getCantidadRequerida());
            sumaNormalPorCombo = sumaNormalPorCombo.add(importeReq);
            importeReqPorProducto.put(prodId, importeReq);

            // Suma el ahorro individual de todas las líneas del producto (RN-PRO-03)
            for (ItemEvaluacionPromocion linea : lineas) {
                DescuentoAplicado previo = resultado.get(linea.indice());
                if (previo != null) {
                    ahorroIndividualActual = ahorroIndividualActual.add(previo.descuentoMonto());
                }
            }
        }

        BigDecimal ahorroCombo = combo.calcularDescuentoCombo(
                sumaNormalPorCombo.setScale(2, RoundingMode.HALF_UP),
                cantidadCombos
        );

        BigDecimal gananciaNeta = ahorroCombo.subtract(ahorroIndividualActual);
        if (gananciaNeta.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        return new ComboCandidato(combo, importeReqPorProducto, ahorroCombo, gananciaNeta);
    }

    private void prorratearCombo(
            ComboCandidato candidato,
            Map<Long, List<ItemEvaluacionPromocion>> lineasPorProducto,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        List<Peso<Long>> pesosProducto = candidato.importeReqPorProducto().entrySet().stream()
                .map(e -> new Peso<>(e.getKey(), e.getValue(), null))
                .toList();

        Map<Long, BigDecimal> descuentoPorProducto = distribuir(candidato.ahorroCombo(), pesosProducto);
        for (Map.Entry<Long, BigDecimal> entry : descuentoPorProducto.entrySet()) {
            List<ItemEvaluacionPromocion> lineas = lineasPorProducto.get(entry.getKey());
            prorratearEntreLineas(candidato.combo(), lineas, entry.getValue(), resultado);
        }
    }

    private void prorratearEntreLineas(
            Promocion promo,
            List<ItemEvaluacionPromocion> lineas,
            BigDecimal montoTotal,
            Map<Integer, DescuentoAplicado> resultado
    ) {
        List<Peso<Integer>> pesos = lineas.stream()
                .map(l -> {
                    BigDecimal bruto = l.precioUnitario().multiply(l.cantidad()).setScale(2, RoundingMode.HALF_UP);
                    return new Peso<>(l.indice(), bruto, bruto);
                })
                .toList();

        Map<Integer, BigDecimal> distribucion = distribuir(montoTotal, pesos);
        for (Map.Entry<Integer, BigDecimal> entry : distribucion.entrySet()) {
            resultado.put(entry.getKey(), new DescuentoAplicado(promo, entry.getValue()));
        }
    }

    private <K> Map<K, BigDecimal> distribuir(BigDecimal total, List<Peso<K>> pesos) {
        Map<K, BigDecimal> salida = new LinkedHashMap<>();
        BigDecimal sumaPesos = pesos.stream().map(Peso::peso).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal acumulado = BigDecimal.ZERO;

        for (int i = 0; i < pesos.size(); i++) {
            Peso<K> actual = pesos.get(i);
            BigDecimal cuota;
            if (i == pesos.size() - 1) {
                cuota = total.subtract(acumulado);
            } else {
                BigDecimal proporcion = actual.peso().divide(sumaPesos, 6, RoundingMode.HALF_UP);
                cuota = total.multiply(proporcion).setScale(2, RoundingMode.HALF_UP);
            }
            // Limita la cuota al bruto de la línea para evitar errores por redondeo
            if (actual.tope() != null && cuota.compareTo(actual.tope()) > 0) {
                cuota = actual.tope();
            }
            acumulado = acumulado.add(cuota);
            salida.put(actual.clave(), cuota);
        }
        return salida;
    }

    private record Peso<K>(K clave, BigDecimal peso, BigDecimal tope) {}

    private record ComboCandidato(
            PromocionCombo combo,
            Map<Long, BigDecimal> importeReqPorProducto,
            BigDecimal ahorroCombo,
            BigDecimal gananciaNeta
    ) {}
}