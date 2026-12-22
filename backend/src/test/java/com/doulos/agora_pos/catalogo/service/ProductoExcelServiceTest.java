package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.domain.AjustadorStockMasivo;
import com.doulos.agora_pos.catalogo.dto.producto.ErrorFilaExcel;
import com.doulos.agora_pos.catalogo.dto.producto.ImportacionExcelResponse;
import com.doulos.agora_pos.catalogo.entity.*;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.*;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoExcelServiceTest {

    private static final String XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Mock private ProductoRepository productoRepository;
    @Mock private ProductoCodigoRepository productoCodigoRepository;
    @Mock private HistorialPrecioRepository historialPrecioRepository;
    @Mock private CategoriaRepository categoriaRepository;
    @Mock private RubroRepository rubroRepository;
    @Mock private AjustadorStockMasivo ajustadorStockMasivo;

    @InjectMocks private ProductoExcelService service;

    private Categoria categoria;
    private Rubro rubro;
    private Producto prod10;
    private Producto prod11;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        categoria = Categoria.builder().id(1L).nombre("Bebidas").activo(true).build();
        rubro = Rubro.builder().id(2L).nombre("Almacén").activo(true).build();

        prod10 = Producto.builder()
                .id(10L).sku("SKU-10").nombre("Yerba 1kg").categoria(categoria).rubro(rubro)
                .plu(10).unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("500.00")).precioVenta(new BigDecimal("800.00"))
                .controlaStock(true).stockActual(new BigDecimal("10.000")).stockMinimo(BigDecimal.ONE).activo(true)
                .build();
        prod11 = Producto.builder()
                .id(11L).sku("SKU-11").nombre("Azúcar 1kg").categoria(categoria).rubro(rubro)
                .plu(11).unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("100.00")).precioVenta(new BigDecimal("150.00"))
                .controlaStock(true).stockActual(new BigDecimal("8.000")).stockMinimo(BigDecimal.ONE).activo(true)
                .build();
    }

    @Test
    @DisplayName("exportarExcel: genera hojas Productos y Catalogos con nuevo_stock vacío y código x1")
    void exportarExcel_generaHojasYColumnasCorrectas() throws Exception {
        ProductoCodigo pack = ProductoCodigo.builder().id(1L).producto(prod10).codigo("779006").unidadesPorBulto(6).build();
        ProductoCodigo unitario = ProductoCodigo.builder().id(2L).producto(prod10).codigo("779001").unidadesPorBulto(1).build();

        when(productoRepository.buscar(null, 1L, 2L, true)).thenReturn(List.of(prod10));
        when(categoriaRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(categoria));
        when(rubroRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(rubro));
        when(productoCodigoRepository.findByProductoIdOrderByUnidadesPorBultoAsc(10L)).thenReturn(List.of(unitario, pack));

        byte[] bytes = service.exportarExcel(1L, 2L, true);

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertNotNull(wb.getSheet("Productos"));
            assertNotNull(wb.getSheet("Catalogos"));

            Row data = wb.getSheet("Productos").getRow(1);
            assertEquals(10.0, data.getCell(0).getNumericCellValue());
            assertEquals("SKU-10", data.getCell(1).getStringCellValue());
            assertEquals(10.0, data.getCell(12).getNumericCellValue());
            assertNull(data.getCell(13));
            assertEquals("779001", data.getCell(14).getStringCellValue());
        }
    }

    @Test
    @DisplayName("RN-STK-11: soloValidar=true resume altas, ediciones, precios y ajustes sin persistir")
    void importarExcel_soloValidar_calculaResumenSinPersistir() throws Exception {
        ProductoCodigo pc10 = ProductoCodigo.builder().id(2L).producto(prod10).codigo("7790010").unidadesPorBulto(1).build();
        when(categoriaRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(categoria));
        when(rubroRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(rubro));
        when(productoRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(prod10));
        when(productoRepository.existsBySkuIgnoreCaseAndIdNot("SKU-10", 10L)).thenReturn(false);
        when(productoRepository.existsByPluAndIdNot(10, 10L)).thenReturn(false);
        when(productoCodigoRepository.findByCodigo("7790010")).thenReturn(Optional.of(pc10));
        when(productoRepository.existsBySkuIgnoreCase("SKU-NEW")).thenReturn(false);
        when(productoRepository.existsByPlu(20)).thenReturn(false);
        when(productoCodigoRepository.findByCodigo("7790020")).thenReturn(Optional.empty());

        MockMultipartFile file = crearArchivoExcel(List.of(
                new Object[]{10L, "SKU-10", "Yerba Edit", "Bebidas", "Almacén", 10, "UNIDAD", 600, 950, "SI", 1, "SI", 10, 15, "7790010"},
                new Object[]{null, "SKU-NEW", "Agua 2L", "Bebidas", "Almacén", 20, "UNIDAD", 200, 400, "SI", 0, "SI", null, 5, "7790020"}
        ));

        ImportacionExcelResponse res = service.importarExcel(file, true, usuario);

        assertTrue(res.valido());
        assertTrue(res.soloValidar());
        assertEquals(1, res.productosACrear());
        assertEquals(1, res.productosAActualizar());
        assertEquals(1, res.cambiosPrecio());
        assertEquals(2, res.ajustesStock());
        assertTrue(res.errores().isEmpty());
        verify(productoRepository, never()).saveAndFlush(any());
        verifyNoInteractions(historialPrecioRepository, ajustadorStockMasivo);
    }

    @Test
    @DisplayName("RN-STK-11: rechaza todo el lote si hay errores de unicidad, catálogo, unidad o valores negativos")
    void importarExcel_conErrores_rechazaTodoElLote() throws Exception {
        ProductoCodigo pcAjeno = ProductoCodigo.builder().id(9L).producto(
                Producto.builder().id(99L).nombre("Otro").build()
        ).codigo("7799999").unidadesPorBulto(1).build();

        when(categoriaRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(categoria));
        when(rubroRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(rubro));
        when(productoRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(prod10));
        when(productoRepository.existsBySkuIgnoreCaseAndIdNot("SKU-DUP", 10L)).thenReturn(false);
        when(productoRepository.existsByPluAndIdNot(10, 10L)).thenReturn(false);
        when(productoCodigoRepository.findByCodigo("7799999")).thenReturn(Optional.of(pcAjeno));

        MockMultipartFile file = crearArchivoExcel(List.of(
                new Object[]{10L, "SKU-DUP", "Prod A", "Bebidas", "Almacén", 10, "UNIDAD", 100, 200, "SI", 0, "SI", 10, 1.5, "7799999"},
                new Object[]{10L, "SKU-DUP", null, "NoExiste", "NoExiste", 0, "CAJA", -1, -5, "SI", -1, "SI", 10, -2, null}
        ));

        ImportacionExcelResponse res = service.importarExcel(file, false, usuario);

        assertFalse(res.valido());
        Set<String> cols = res.errores().stream().map(ErrorFilaExcel::columna).collect(Collectors.toSet());
        assertTrue(cols.containsAll(Set.of(
                "id", "sku", "nombre", "categoria", "rubro", "plu", "unidad_medida",
                "precio_compra", "precio_venta", "stock_minimo", "nuevo_stock", "codigo_barras"
        )));
        verify(productoRepository, never()).saveAndFlush(any());
        verifyNoInteractions(historialPrecioRepository, ajustadorStockMasivo);
    }

    @Test
    @DisplayName("RN-STK-11: actualiza costo antes de ajustar stock, ignora stock si nuevo_stock es vacío y crea nuevos")
    void importarExcel_confirmar_actualizaCostoAntesDeAjustarYCreaNuevo() throws Exception {
        ProductoCodigo pc10 = ProductoCodigo.builder().id(2L).producto(prod10).codigo("7790010").unidadesPorBulto(1).build();

        when(categoriaRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(categoria));
        when(rubroRepository.findByActivoTrueOrderByNombreAsc()).thenReturn(List.of(rubro));
        when(productoRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(prod10));
        when(productoRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(prod11));
        when(productoRepository.existsBySkuIgnoreCaseAndIdNot("SKU-10", 10L)).thenReturn(false);
        when(productoRepository.existsByPluAndIdNot(10, 10L)).thenReturn(false);
        when(productoCodigoRepository.findByCodigo("7790010")).thenReturn(Optional.of(pc10));
        when(productoRepository.existsBySkuIgnoreCaseAndIdNot("SKU-11", 11L)).thenReturn(false);
        when(productoRepository.existsByPluAndIdNot(11, 11L)).thenReturn(false);
        when(productoRepository.existsBySkuIgnoreCase("SKU-NEW")).thenReturn(false);
        when(productoCodigoRepository.findByCodigo("7790099")).thenReturn(Optional.empty());
        when(productoCodigoRepository.existsByCodigo("7790010")).thenReturn(true);
        when(productoCodigoRepository.existsByCodigo("7790099")).thenReturn(false);
        when(productoRepository.saveAndFlush(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 20L);
            return p;
        });

        MockMultipartFile file = crearArchivoExcel(List.of(
                new Object[]{10L, "SKU-10", "Yerba 1kg", "Bebidas", "Almacén", 10, "UNIDAD", 650, 1000, "SI", 1, "SI", 10, 14, "7790010"},
                new Object[]{11L, "SKU-11", "Azúcar 1kg", "Bebidas", "Almacén", 11, "UNIDAD", 100, 180, "SI", 1, "SI", 99, null, null},
                new Object[]{null, "SKU-NEW", "Fideos", "Bebidas", "Almacén", null, "UNIDAD", 300, 500, "SI", 2, "SI", null, 6, "7790099"}
        ));

        ImportacionExcelResponse res = service.importarExcel(file, false, usuario);

        assertTrue(res.valido());
        assertEquals(1, res.productosACrear());
        assertEquals(2, res.productosAActualizar());
        assertEquals(2, res.cambiosPrecio());
        assertEquals(2, res.ajustesStock());
        assertEquals(0, new BigDecimal("650.00").compareTo(prod10.getPrecioCompra()));

        // Verifica que HistorialPrecio se guarda antes del ajuste de stock de prod10
        InOrder orden = inOrder(historialPrecioRepository, ajustadorStockMasivo);
        orden.verify(historialPrecioRepository).save(any(HistorialPrecio.class));
        orden.verify(ajustadorStockMasivo).registrarAjustePorDelta(
                eq(10L), argThat(d -> d.compareTo(new BigDecimal("4.000")) == 0), eq("Ajuste masivo por Excel"), eq(usuario)
        );
        verify(ajustadorStockMasivo).registrarAjustePorDelta(
                eq(20L), argThat(d -> d.compareTo(new BigDecimal("6.000")) == 0), eq("Ajuste masivo por Excel"), eq(usuario)
        );
        verify(ajustadorStockMasivo, never()).registrarAjustePorDelta(eq(11L), any(), any(), any());
        verify(productoCodigoRepository, times(1)).save(any(ProductoCodigo.class));
    }

    @Test
    @DisplayName("Rechaza archivo nulo, vacío, corrupto o sin filas de datos con IllegalArgumentException")
    void importarExcel_archivosInvalidos_lanzanIllegalArgument() throws Exception {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "vacio.xlsx", XLSX_MIME, new byte[0]);
        MockMultipartFile corrupto = new MockMultipartFile("archivo", "mal.xlsx", XLSX_MIME, new byte[]{1, 2, 3});
        MockMultipartFile sinFilas = crearArchivoExcel(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.importarExcel(null, false, usuario));
        assertThrows(IllegalArgumentException.class, () -> service.importarExcel(vacio, false, usuario));
        assertThrows(IllegalArgumentException.class, () -> service.importarExcel(corrupto, false, usuario));
        assertThrows(IllegalArgumentException.class, () -> service.importarExcel(sinFilas, false, usuario));
    }

    private MockMultipartFile crearArchivoExcel(List<Object[]> filas) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Productos");
            Row header = sheet.createRow(0);
            String[] cols = {
                    "id", "sku", "nombre", "categoria", "rubro", "plu", "unidad_medida",
                    "precio_compra", "precio_venta", "controla_stock", "stock_minimo",
                    "activo", "stock_actual", "nuevo_stock", "codigo_barras"
            };
            for (int c = 0; c < cols.length; c++) {
                header.createCell(c).setCellValue(cols[c]);
            }
            for (int r = 0; r < filas.size(); r++) {
                Row row = sheet.createRow(r + 1);
                Object[] values = filas.get(r);
                for (int c = 0; c < values.length; c++) {
                    Object v = values[c];
                    if (v instanceof Number n) {
                        row.createCell(c).setCellValue(n.doubleValue());
                    } else if (v instanceof String s) {
                        row.createCell(c).setCellValue(s);
                    }
                }
            }
            wb.write(out);
            return new MockMultipartFile("archivo", "productos.xlsx", XLSX_MIME, out.toByteArray());
        }
    }
}