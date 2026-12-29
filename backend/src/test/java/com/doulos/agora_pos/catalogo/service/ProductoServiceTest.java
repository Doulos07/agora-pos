package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.entity.*;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.HistorialPrecioRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoCodigoRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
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

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock private ProductoRepository productoRepository;
    @Mock private ProductoCodigoRepository productoCodigoRepository;
    @Mock private HistorialPrecioRepository historialPrecioRepository;
    @Mock private CategoriaService categoriaService;
    @Mock private RubroService rubroService;

    @InjectMocks private ProductoService service;

    private Categoria categoria;
    private Rubro rubro;
    private Producto producto;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        categoria = Categoria.builder().id(1L).nombre("Bebidas").activo(true).build();
        rubro = Rubro.builder().id(2L).nombre("Almacén").activo(true).build();
        usuario = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        producto = Producto.builder()
                .id(10L).sku("SKU-1").nombre("Gaseosa 2L").categoria(categoria).rubro(rubro)
                .plu(101).unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("500.00")).precioVenta(new BigDecimal("800.00"))
                .controlaStock(true).stockActual(BigDecimal.TEN).stockMinimo(BigDecimal.ONE).activo(true)
                .build();
    }

    @Test
    @DisplayName("crear: guarda producto con stockMinimo default 0.000 y rechaza SKU o PLU duplicado (409)")
    void crear_validoYDuplicados() {
        CrearProductoRequest dto = new CrearProductoRequest(
                "  SKU-NEW  ", "  Agua 1L  ", 1L, 2L, 200, UnidadMedida.UNIDAD,
                new BigDecimal("100.00"), new BigDecimal("200.00"), true, null, "  https://cdn.example.com/agua.png  "
        );
        when(productoRepository.existsBySkuIgnoreCase("SKU-NEW")).thenReturn(false);
        when(productoRepository.existsByPlu(200)).thenReturn(false);
        when(categoriaService.obtenerActiva(1L)).thenReturn(categoria);
        when(rubroService.obtenerActivo(2L)).thenReturn(rubro);
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(11L);
            return p;
        });

        ProductoResponse res = service.crear(dto);
        assertEquals(11L, res.id());
        assertEquals("SKU-NEW", res.sku());
        assertEquals("https://cdn.example.com/agua.png", res.imagenUrl());
        assertEquals(new BigDecimal("0.000"), res.stockMinimo());

        when(productoRepository.existsBySkuIgnoreCase("SKU-NEW")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.crear(dto)).getStatus());

        when(productoRepository.existsBySkuIgnoreCase("SKU-NEW")).thenReturn(false);
        when(productoRepository.existsByPlu(200)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(BusinessException.class, () -> service.crear(dto)).getStatus());
    }

    @Test
    @DisplayName("RN-STK-03: cambiarPrecios guarda historial solo si cambió compra o venta y rechaza negativos")
    void cambiarPrecios_historialYValidacion() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));

        // Sin cambios: no guarda historial
        service.cambiarPrecios(10L, new CambiarPreciosRequest(new BigDecimal("500.00"), new BigDecimal("800.00")), usuario);
        verify(historialPrecioRepository, never()).save(any());

        // Con cambio: guarda historial y actualiza precios
        ProductoResponse res = service.cambiarPrecios(
                10L, new CambiarPreciosRequest(new BigDecimal("550.00"), new BigDecimal("900.00")), usuario
        );
        assertEquals(new BigDecimal("550.00"), res.precioCompra());
        assertEquals(new BigDecimal("900.00"), res.precioVenta());
        verify(historialPrecioRepository).save(any(HistorialPrecio.class));

        // Precio negativo -> IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () ->
                service.cambiarPrecios(10L, new CambiarPreciosRequest(new BigDecimal("-0.01"), BigDecimal.TEN), usuario)
        );
    }

    @Test
    @DisplayName("agregarCodigo y buscarPorCodigo: calcula precio por bulto/especial y rechaza duplicado o inactivo")
    void codigosDeBarras_presentacionYErrores() {
        when(productoRepository.findById(10L)).thenReturn(Optional.of(producto));
        when(productoCodigoRepository.existsByCodigo("7790001")).thenReturn(false);
        when(productoCodigoRepository.save(any(ProductoCodigo.class))).thenAnswer(inv -> inv.getArgument(0));

        // Pack x6 sin precio especial -> 6 * 800 = 4800.00
        ProductoCodigoResponse packNormal = service.agregarCodigo(10L, new ProductoCodigoRequest(" 7790001 ", 6, null));
        assertEquals(new BigDecimal("4800.00"), packNormal.precioPresentacion());

        // Pack x6 con precio especial -> 4500.00
        when(productoCodigoRepository.existsByCodigo("7790002")).thenReturn(false);
        ProductoCodigoResponse packEspecial = service.agregarCodigo(10L, new ProductoCodigoRequest("7790002", 6, new BigDecimal("4500.00")));
        assertEquals(new BigDecimal("4500.00"), packEspecial.precioPresentacion());

        // Código duplicado -> 409
        when(productoCodigoRepository.existsByCodigo("7790001")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(BusinessException.class, () -> service.agregarCodigo(10L, new ProductoCodigoRequest("7790001", 1, null))).getStatus());

        // Producto inactivo al escanear código -> 422
        producto.setActivo(false);
        ProductoCodigo pc = ProductoCodigo.builder().id(5L).producto(producto).codigo("7790001").unidadesPorBulto(1).build();
        when(productoCodigoRepository.findByCodigo("7790001")).thenReturn(Optional.of(pc));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.buscarPorCodigo("7790001")).getStatus());
    }

    @Test
    @DisplayName("eliminarCodigo y obtenerCodigoOperable: rechazan código de otro producto con 422")
    void codigos_pertenenciaAProducto() {
        ProductoCodigo pc = ProductoCodigo.builder().id(5L).producto(producto).codigo("7790001").unidadesPorBulto(1).build();
        when(productoCodigoRepository.findById(5L)).thenReturn(Optional.of(pc));

        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.eliminarCodigo(99L, 5L)).getStatus());
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> service.obtenerCodigoOperable(5L, 99L)).getStatus());

        service.eliminarCodigo(10L, 5L);
        verify(productoCodigoRepository).delete(pc);
    }

    @Test
    @DisplayName("Producto.actualizarStock: respeta controlaStock y permiteNegativo")
    void actualizarStock_particiones() {
        // Borde exacto: 10 - 10 = 0
        producto.actualizarStock(new BigDecimal("-10"), false);
        assertEquals(new BigDecimal("0.000"), producto.getStockActual());

        // Exceso sin negativo -> IllegalStateException
        assertThrows(IllegalStateException.class, () -> producto.actualizarStock(new BigDecimal("-0.001"), false));

        // Con permiteNegativo = true -> permite quedar negativo
        producto.actualizarStock(new BigDecimal("-2"), true);
        assertEquals(new BigDecimal("-2.000"), producto.getStockActual());

        // Sin control de stock -> no modifica stockActual
        producto.setControlaStock(false);
        producto.actualizarStock(new BigDecimal("-50"), false);
        assertEquals(new BigDecimal("-2.000"), producto.getStockActual());
    }

    @Test
    @DisplayName("obtenerDetalle y buscarPorPlu: lanzan 404 si no existen")
    void busquedas_inexistentes_lanzan404() {
        when(productoRepository.findWithRefsById(99L)).thenReturn(Optional.empty());
        when(productoRepository.findByPluAndActivoTrue(999)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.obtenerDetalle(99L));
        assertThrows(ResourceNotFoundException.class, () -> service.buscarPorPlu(999));
    }
}