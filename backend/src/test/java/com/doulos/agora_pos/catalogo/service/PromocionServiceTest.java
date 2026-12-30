package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.dto.promocion.CrearPromocionRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionProductoItemRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionResponse;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.promocion.PromocionLlevaPaga;
import com.doulos.agora_pos.catalogo.repository.PromocionRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromocionServiceTest {

    @Mock private PromocionRepository promocionRepository;
    @Mock private CategoriaService categoriaService;
    @Mock private RubroService rubroService;
    @Mock private ProductoService productoService;

    @InjectMocks private PromocionService service;

    private Categoria categoria;
    private Producto prod1;
    private Producto prod2;
    private OffsetDateTime inicio;
    private OffsetDateTime fin;

    @BeforeEach
    void setUp() {
        categoria = Categoria.builder().id(1L).nombre("Bebidas").activo(true).build();
        prod1 = Producto.builder().id(10L).nombre("Fernet").activo(true).build();
        prod2 = Producto.builder().id(20L).nombre("Cola").activo(true).build();
        inicio = OffsetDateTime.now(ZoneOffset.UTC).minusHours(1);
        fin = OffsetDateTime.now(ZoneOffset.UTC).plusHours(2);
    }

    @Test
    @DisplayName("crear: instancia PORCENTAJE por categoría y COMBO con 2 productos")
    void crear_porcentajeYCombo_validos() {
        when(categoriaService.obtenerActiva(1L)).thenReturn(categoria);
        when(promocionRepository.saveAndFlush(any(Promocion.class))).thenAnswer(inv -> {
            Promocion p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 100L);
            return p;
        });
        when(promocionRepository.save(any(Promocion.class))).thenAnswer(inv -> inv.getArgument(0));

        PromocionResponse porcentaje = service.crear(new CrearPromocionRequest(
                "15% Bebidas", TipoPromocion.PORCENTAJE, new BigDecimal("15.00"),
                null, null, null, 1L, null, inicio, fin, List.of()
        ));
        assertEquals(TipoPromocion.PORCENTAJE, porcentaje.tipo());
        assertEquals(1L, porcentaje.categoriaId());

        when(productoService.obtenerActivo(10L)).thenReturn(prod1);
        when(productoService.obtenerActivo(20L)).thenReturn(prod2);

        PromocionResponse combo = service.crear(new CrearPromocionRequest(
                "Combo Fernet", TipoPromocion.COMBO, null,
                null, null, new BigDecimal("5000.00"), null, null, inicio, fin,
                List.of(
                        new PromocionProductoItemRequest(10L, BigDecimal.ONE),
                        new PromocionProductoItemRequest(20L, new BigDecimal("2"))
                )
        ));
        assertEquals(TipoPromocion.COMBO, combo.tipo());
        assertEquals(2, combo.productos().size());
    }

    @Test
    @DisplayName("RN-PRO-04 y RN-PRO-05: rechaza alcances inválidos, combo < 2 productos y producto duplicado (422)")
    void crear_reglasDeAlcanceYCombo() {
        // Sin ningún alcance
        assertUnprocessable(() -> service.crear(new CrearPromocionRequest(
                "Sin alcance", TipoPromocion.PORCENTAJE, BigDecimal.TEN, null, null, null, null, null, inicio, fin, List.of()
        )));
        // Categoría y rubro simultáneos
        assertUnprocessable(() -> service.crear(new CrearPromocionRequest(
                "Doble alcance", TipoPromocion.PORCENTAJE, BigDecimal.TEN, null, null, null, 1L, 2L, inicio, fin, List.of()
        )));
        // COMBO con categoría
        assertUnprocessable(() -> service.crear(new CrearPromocionRequest(
                "Combo con cat", TipoPromocion.COMBO, null, null, null, BigDecimal.TEN, 1L, null, inicio, fin,
                List.of(new PromocionProductoItemRequest(10L, BigDecimal.ONE), new PromocionProductoItemRequest(20L, BigDecimal.ONE))
        )));
        // COMBO con 1 solo producto
        assertUnprocessable(() -> service.crear(new CrearPromocionRequest(
                "Combo 1 prod", TipoPromocion.COMBO, null, null, null, BigDecimal.TEN, null, null, inicio, fin,
                List.of(new PromocionProductoItemRequest(10L, BigDecimal.ONE))
        )));

        when(productoService.obtenerActivo(10L)).thenReturn(prod1);
        assertUnprocessable(() -> service.crear(new CrearPromocionRequest(
                "Combo dup", TipoPromocion.COMBO, null, null, null, BigDecimal.TEN, null, null, inicio, fin,
                List.of(new PromocionProductoItemRequest(10L, BigDecimal.ONE), new PromocionProductoItemRequest(10L, BigDecimal.ONE))
        )));
    }

    @Test
    @DisplayName("Casos límite en subclases: fechas invertidas, porcentaje > 100, lleva <= paga")
    void crear_casosLimiteDeDominio() {
        when(categoriaService.obtenerActiva(1L)).thenReturn(categoria);

        // fechaFin igual a fechaInicio
        assertThrows(IllegalArgumentException.class, () -> service.crear(new CrearPromocionRequest(
                "Fechas iguales", TipoPromocion.PORCENTAJE, BigDecimal.TEN, null, null, null, 1L, null, inicio, inicio, List.of()
        )));
        // LLEVA_PAGA con cantidadPaga == cantidadRequerida
        assertThrows(IllegalArgumentException.class, () -> service.crear(new CrearPromocionRequest(
                "2x2 inválido", TipoPromocion.LLEVA_PAGA, null, 2, 2, null, 1L, null, inicio, fin, List.of()
        )));
        // PRECIO_CANTIDAD con cantidadRequerida = 1
        assertThrows(IllegalArgumentException.class, () -> service.crear(new CrearPromocionRequest(
                "Cant 1 inválida", TipoPromocion.PRECIO_CANTIDAD, null, 1, null, BigDecimal.TEN, 1L, null, inicio, fin, List.of()
        )));
    }

    @Test
    @DisplayName("buscar: lanza 404 si no existe")
    void buscar_inexistente_lanza404() {
        when(promocionRepository.findWithDetalleById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.buscar(99L));
    }

    @Test
    @DisplayName("crear: rechaza cantidad fraccionaria en producto UNIDAD antes de guardar cabecera")
    void crear_cantidadFraccionariaEnUnidad_lanzaIllegalArgument() {
        when(productoService.obtenerActivo(10L)).thenReturn(prod1);

        assertThrows(IllegalArgumentException.class, () -> service.crear(new CrearPromocionRequest(
                "Combo inválido", TipoPromocion.COMBO, null, null, null, new BigDecimal("5000.00"),
                null, null, inicio, fin,
                List.of(
                        new PromocionProductoItemRequest(10L, new BigDecimal("1.5")),
                        new PromocionProductoItemRequest(20L, BigDecimal.ONE)
                )
        )));
        verify(promocionRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("editar: actualiza nombre, regla y agrega un segundo producto en LLEVA_PAGA; rechaza cambio de tipo (422)")
    void editar_agregaProductoYRechazaCambioTipo() {
        PromocionLlevaPaga promo = new PromocionLlevaPaga("2x1 Alfajor A", 2, 1, null, null, inicio, fin);
        ReflectionTestUtils.setField(promo, "id", 50L);
        promo.agregarProducto(prod1, BigDecimal.ONE);

        when(promocionRepository.findWithDetalleById(50L)).thenReturn(Optional.of(promo));
        when(productoService.obtenerActivo(10L)).thenReturn(prod1);
        when(productoService.obtenerActivo(20L)).thenReturn(prod2);
        when(promocionRepository.save(any(Promocion.class))).thenAnswer(inv -> inv.getArgument(0));

        PromocionResponse res = service.editar(50L, new CrearPromocionRequest(
                "2x1 Alfajores", TipoPromocion.LLEVA_PAGA, null,
                2, 1, null, null, null, inicio, fin,
                List.of(
                        new PromocionProductoItemRequest(10L, BigDecimal.ONE),
                        new PromocionProductoItemRequest(20L, BigDecimal.ONE)
                )
        ));

        assertEquals("2x1 Alfajores", res.nombre());
        assertEquals(2, res.productos().size());
        verify(promocionRepository).flush();

        assertUnprocessable(() -> service.editar(50L, new CrearPromocionRequest(
                "Cambio tipo", TipoPromocion.PORCENTAJE, BigDecimal.TEN,
                null, null, null, 1L, null, inicio, fin, List.of()
        )));
    }

    private void assertUnprocessable(Runnable accion) {
        BusinessException ex = assertThrows(BusinessException.class, accion::run);
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
    }
}