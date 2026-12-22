package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.domain.DescuentoAplicado;
import com.doulos.agora_pos.catalogo.domain.ItemEvaluacionPromocion;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.entity.promocion.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EvaluadorPromocionesTest {

    private EvaluadorPromociones evaluador;
    private Categoria catBebidas;
    private Categoria catSnacks;
    private Rubro rubAlmacen;
    private Rubro rubVerduleria;
    private Producto fernet;
    private Producto cola;
    private Producto hielo;
    private OffsetDateTime inicio;
    private OffsetDateTime fin;

    @BeforeEach
    void setUp() {
        evaluador = new EvaluadorPromociones();
        catBebidas = Categoria.builder().id(1L).nombre("Bebidas").activo(true).build();
        catSnacks = Categoria.builder().id(2L).nombre("Snacks").activo(true).build();
        rubAlmacen = Rubro.builder().id(10L).nombre("Almacén").activo(true).build();
        rubVerduleria = Rubro.builder().id(20L).nombre("Verdulería").activo(true).build();

        fernet = crearProducto(100L, "Fernet", catBebidas, rubAlmacen, "4000.00");
        cola = crearProducto(200L, "Cola 2.25L", catBebidas, rubAlmacen, "1500.00");
        hielo = crearProducto(300L, "Hielo", catSnacks, rubVerduleria, "1000.00");

        inicio = OffsetDateTime.now(ZoneOffset.UTC).minusHours(1);
        fin = OffsetDateTime.now(ZoneOffset.UTC).plusHours(2);
    }

    @Test
    @DisplayName("Entradas vacías o ítems libres no producen descuentos")
    void evaluar_vacioOItemLibre_devuelveMapaVacio() {
        PromocionPorcentaje promo = new PromocionPorcentaje("10% Bebidas", new BigDecimal("10.00"), catBebidas, null, inicio, fin);
        ItemEvaluacionPromocion libre = new ItemEvaluacionPromocion(0, null, new BigDecimal("500.00"), BigDecimal.ONE);

        assertTrue(evaluador.evaluar(null, List.of(promo)).isEmpty());
        assertTrue(evaluador.evaluar(List.of(), List.of(promo)).isEmpty());
        assertTrue(evaluador.evaluar(List.of(libre), List.of()).isEmpty());
        assertTrue(evaluador.evaluar(List.of(libre), List.of(promo)).isEmpty());
    }

    @Test
    @DisplayName("PORCENTAJE: aplica por producto, categoría y rubro según alcance")
    void evaluar_porcentaje_porAlcances() {
        PromocionPorcentaje porCat = new PromocionPorcentaje("10% Bebidas", new BigDecimal("10.00"), catBebidas, null, inicio, fin);
        PromocionPorcentaje porRubro = new PromocionPorcentaje("20% Verdulería", new BigDecimal("20.00"), null, rubVerduleria, inicio, fin);
        PromocionPorcentaje porProd = new PromocionPorcentaje("15% Fernet", new BigDecimal("15.00"), null, null, inicio, fin);
        ReflectionTestUtils.setField(porProd, "id", 1L);
        porProd.agregarProducto(fernet, BigDecimal.ONE);

        List<ItemEvaluacionPromocion> carrito = List.of(
                new ItemEvaluacionPromocion(0, fernet, new BigDecimal("4000.00"), BigDecimal.ONE),
                new ItemEvaluacionPromocion(1, cola, new BigDecimal("1500.00"), BigDecimal.ONE),
                new ItemEvaluacionPromocion(2, hielo, new BigDecimal("1000.00"), BigDecimal.ONE)
        );

        Map<Integer, DescuentoAplicado> res = evaluador.evaluar(carrito, List.of(porCat, porRubro, porProd));

        // Fernet: gana 15% ($600) sobre 10% categoría ($400) por RN-PRO-03
        assertSame(porProd, res.get(0).promocion());
        assertEquals(new BigDecimal("600.00"), res.get(0).descuentoMonto());
        // Cola: aplica 10% categoría ($150)
        assertSame(porCat, res.get(1).promocion());
        assertEquals(new BigDecimal("150.00"), res.get(1).descuentoMonto());
        // Hielo: aplica 20% rubro ($200)
        assertSame(porRubro, res.get(2).promocion());
        assertEquals(new BigDecimal("200.00"), res.get(2).descuentoMonto());
    }

    @Test
    @DisplayName("LLEVA_PAGA: calcula bloques completos (3x2) y suma líneas repetidas del mismo producto")
    void evaluar_llevaPaga_bloquesYLineasRepetidas() {
        PromocionLlevaPaga promo3x2 = new PromocionLlevaPaga("3x2 Bebidas", 3, 2, catBebidas, null, inicio, fin);

        // 2 unidades: no alcanza el mínimo de 3
        Map<Integer, DescuentoAplicado> insuficiente = evaluador.evaluar(
                List.of(new ItemEvaluacionPromocion(0, cola, new BigDecimal("1500.00"), new BigDecimal("2"))),
                List.of(promo3x2)
        );
        assertTrue(insuficiente.isEmpty());

        // Mismo producto en dos líneas (1u + 2u = 3u): 1 unidad gratis ($1500) prorrateada 500 / 1000
        Map<Integer, DescuentoAplicado> repetido = evaluador.evaluar(
                List.of(
                        new ItemEvaluacionPromocion(0, cola, new BigDecimal("1500.00"), BigDecimal.ONE),
                        new ItemEvaluacionPromocion(1, cola, new BigDecimal("1500.00"), new BigDecimal("2"))
                ),
                List.of(promo3x2)
        );
        assertEquals(new BigDecimal("500.00"), repetido.get(0).descuentoMonto());
        assertEquals(new BigDecimal("1000.00"), repetido.get(1).descuentoMonto());

        // 6 unidades (ej. bulto normalizado): 2 bloques -> $3000 de ahorro
        Map<Integer, DescuentoAplicado> bulto = evaluador.evaluar(
                List.of(new ItemEvaluacionPromocion(0, cola, new BigDecimal("1500.00"), new BigDecimal("6"))),
                List.of(promo3x2)
        );
        assertEquals(new BigDecimal("3000.00"), bulto.get(0).descuentoMonto());
    }

    @Test
    @DisplayName("PRECIO_CANTIDAD: calcula ahorro por bloque e ignora si no mejora el precio normal")
    void evaluar_precioCantidad_ahorroYSinAhorro() {
        PromocionPrecioCantidad oferta = new PromocionPrecioCantidad("2x $2500", 2, new BigDecimal("2500.00"), catBebidas, null, inicio, fin);
        PromocionPrecioCantidad masCara = new PromocionPrecioCantidad("2x $3500", 2, new BigDecimal("3500.00"), catBebidas, null, inicio, fin);

        // 5 unidades a $1500 -> 2 bloques (4u) con ahorro $500 c/u = $1000
        Map<Integer, DescuentoAplicado> res = evaluador.evaluar(
                List.of(new ItemEvaluacionPromocion(0, cola, new BigDecimal("1500.00"), new BigDecimal("5"))),
                List.of(oferta)
        );
        assertEquals(new BigDecimal("1000.00"), res.get(0).descuentoMonto());

        // Precio promocional superior al normal -> no aplica descuento
        Map<Integer, DescuentoAplicado> sinAhorro = evaluador.evaluar(
                List.of(new ItemEvaluacionPromocion(0, cola, new BigDecimal("1500.00"), new BigDecimal("2"))),
                List.of(masCara)
        );
        assertTrue(sinAhorro.isEmpty());
    }

    @Test
    @DisplayName("RN-PRO-03: elige el combo con mayor ganancia neta frente a combos solapados e individuales")
    void evaluar_combos_eligeMayorGananciaYProrrateaCentavos() {
        // Combo A (Fernet + Cola a $5000 -> ahorro $500)
        PromocionCombo comboChico = new PromocionCombo("Combo Chico", new BigDecimal("5000.00"), inicio, fin);
        ReflectionTestUtils.setField(comboChico, "id", 10L);
        comboChico.agregarProducto(fernet, BigDecimal.ONE);
        comboChico.agregarProducto(cola, BigDecimal.ONE);

        // Combo B (Fernet + Cola + Hielo a $5500 -> normal $6500, ahorro $1000)
        PromocionCombo comboGrande = new PromocionCombo("Combo Previa", new BigDecimal("5500.00"), inicio, fin);
        ReflectionTestUtils.setField(comboGrande, "id", 11L);
        comboGrande.agregarProducto(fernet, BigDecimal.ONE);
        comboGrande.agregarProducto(cola, BigDecimal.ONE);
        comboGrande.agregarProducto(hielo, BigDecimal.ONE);

        // Individual de 10% sobre bebidas ($400 + $150 = $550 -> vence a comboChico, pierde contra comboGrande)
        PromocionPorcentaje ind10 = new PromocionPorcentaje("10% Bebidas", new BigDecimal("10.00"), catBebidas, null, inicio, fin);

        List<ItemEvaluacionPromocion> carrito = List.of(
                new ItemEvaluacionPromocion(0, fernet, new BigDecimal("4000.00"), BigDecimal.ONE),
                new ItemEvaluacionPromocion(1, cola, new BigDecimal("1500.00"), BigDecimal.ONE),
                new ItemEvaluacionPromocion(2, hielo, new BigDecimal("1000.00"), BigDecimal.ONE)
        );

        // Aunque comboChico esté primero en la lista, debe ganar comboGrande ($1000 > $550)
        Map<Integer, DescuentoAplicado> res = evaluador.evaluar(carrito, List.of(ind10, comboChico, comboGrande));
        assertSame(comboGrande, res.get(0).promocion());
        assertSame(comboGrande, res.get(1).promocion());
        assertSame(comboGrande, res.get(2).promocion());

        // La suma prorrateada absorbe centavos y cierra exacto en $1000.00
        BigDecimal totalDescuento = res.values().stream()
                .map(DescuentoAplicado::descuentoMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, new BigDecimal("1000.00").compareTo(totalDescuento));

        // Sin comboGrande, la individual ($550) supera a comboChico ($500) y se conserva
        Map<Integer, DescuentoAplicado> sinGrande = evaluador.evaluar(carrito, List.of(ind10, comboChico));
        assertSame(ind10, sinGrande.get(0).promocion());
        assertSame(ind10, sinGrande.get(1).promocion());
        assertNull(sinGrande.get(2));
    }

    @Test
    @DisplayName("RN-PRO-01: Promocion.estaVigente valida bordes inclusivos, sin fechaFin e inactiva")
    void promocion_estaVigente_bordesYEstado() {
        PromocionPorcentaje acotada = new PromocionPorcentaje("Acotada", BigDecimal.TEN, catBebidas, null, inicio, fin);
        assertTrue(acotada.estaVigente(inicio));
        assertTrue(acotada.estaVigente(fin));
        assertFalse(acotada.estaVigente(inicio.minusSeconds(1)));
        assertFalse(acotada.estaVigente(fin.plusSeconds(1)));

        acotada.desactivar();
        assertFalse(acotada.estaVigente(inicio.plusMinutes(5)));
        acotada.activar();
        assertTrue(acotada.estaVigente(inicio.plusMinutes(5)));

        PromocionPorcentaje sinFin = new PromocionPorcentaje("Sin fin", BigDecimal.TEN, catBebidas, null, inicio, null);
        assertTrue(sinFin.estaVigente(fin.plusYears(1)));
    }

    private Producto crearProducto(Long id, String nombre, Categoria cat, Rubro rub, String precioVenta) {
        return Producto.builder()
                .id(id).nombre(nombre).categoria(cat).rubro(rub)
                .unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("500.00"))
                .precioVenta(new BigDecimal(precioVenta))
                .activo(true).build();
    }
}