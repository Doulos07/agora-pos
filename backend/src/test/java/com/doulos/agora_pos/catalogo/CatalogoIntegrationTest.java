package com.doulos.agora_pos.catalogo;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.repository.HistorialPrecioRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private HistorialPrecioRepository historialPrecioRepository;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private JdbcClient jdbcClient;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Ciclo HTTP: categoría/rubro -> producto -> cambio de precios con historial -> códigos pack -> promo")
    void cicloCompletoCatalogo_contraPostgresTest() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // 1. Crea categoría y rubro
        Long catId = crearYExtraerId(token, "/api/categorias", "{\"nombre\":\"Bebidas CatTest\"}");
        Long rubId = crearYExtraerId(token, "/api/rubros", "{\"nombre\":\"Almacén CatTest\"}");

        // 2. Crea producto y valida búsqueda por PLU y listado de reposición (stock 0 <= stockMinimo 5)
        Long prodId = crearYExtraerId(token, "/api/productos", """
                {
                  "sku": "SKU-CAT-01",
                  "nombre": "Cerveza Lata 473ml",
                  "categoriaId": %d,
                  "rubroId": %d,
                  "plu": 9901,
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 700.00,
                  "precioVenta": 1200.00,
                  "controlaStock": true,
                  "stockMinimo": 5.000
                }
                """.formatted(catId, rubId));

        mockMvc.perform(get("/api/productos/plu/9901").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(prodId));

        mockMvc.perform(get("/api/productos/reposicion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + prodId + ")]").exists());

        // 3. RN-STK-03: mismo precio no genera historial; precio nuevo sí registra 1 entrada
        mockMvc.perform(patch("/api/productos/{id}/precios", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":700.00,\"precioVenta\":1200.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/productos/{id}/precios", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":750.00,\"precioVenta\":1300.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/productos/{id}/historial-precios", prodId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].precioVentaNuevo").value(1300.00));

        // 4. Agrega código de barras pack x6 con precio especial y lo busca por código
        mockMvc.perform(post("/api/productos/{id}/codigos", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"779999900001\",\"unidadesPorBulto\":6,\"precioEspecial\":7200.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioPresentacion").value(7200.00));

        mockMvc.perform(get("/api/productos/codigo/779999900001").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadesPorBulto").value(6));

        // 5. Crea promoción vigente sobre la categoría y verifica listado soloVigentes
        Long promoId = crearYExtraerId(token, "/api/promociones", """
                {
                  "nombre": "10%% Bebidas CatTest",
                  "tipo": "PORCENTAJE",
                  "porcentajeDescuento": 10.00,
                  "categoriaId": %d
                }
                """.formatted(catId));

        mockMvc.perform(get("/api/promociones").param("soloVigentes", "true").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + promoId + ")]").exists());
    }

    @Test
    @DisplayName("RN-STK-11: round-trip Excel actualiza costo antes del ajuste, crea nuevos, ignora stock_actual y cuadra RN-CON-10")
    void excelRoundTrip_contraPostgresTest_actualizaPrecioStockYReconcilia() throws Exception {
        String token = obtenerAccessTokenAdmin();
        String xlsxMime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

        // Configura cuentas automáticas para que los ajustes de stock emitan asiento
        Long ccMerc = cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, "1.1.48.01", "Mercaderías Excel Test", TipoCuentaContable.ACTIVO, true)
        ).id();
        Long ccAjuste = cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, "5.1.48.01", "Ajustes Excel Test", TipoCuentaContable.EGRESO, true)
        ).id();
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, ccMerc);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.AJUSTES_STOCK, ccAjuste);

        Long catId = crearYExtraerId(token, "/api/categorias", "{\"nombre\":\"Bebidas ExcelTest\"}");
        Long rubId = crearYExtraerId(token, "/api/rubros", "{\"nombre\":\"Almacén ExcelTest\"}");
        Long prodId = crearYExtraerId(token, "/api/productos", """
                {
                  "sku": "SKU-XLS-01",
                  "nombre": "Yerba Excel",
                  "categoriaId": %d,
                  "rubroId": %d,
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 500.00,
                  "precioVenta": 800.00,
                  "controlaStock": true,
                  "stockMinimo": 2.000
                }
                """.formatted(catId, rubId));

        mockMvc.perform(post("/api/stock/ajustes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":" + prodId + ",\"direccion\":\"ENTRADA\",\"cantidad\":10,\"motivo\":\"Inicial\"}"))
                .andExpect(status().isCreated());

        // 1. Exporta Excel filtrado
        byte[] exportado = mockMvc.perform(get("/api/productos/excel")
                        .header("Authorization", "Bearer " + token)
                        .param("categoriaId", catId.toString())
                        .param("rubroId", rubId.toString())
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        // 2. Edita fila existente (costo 500->600, venta 800->1000, nuevo_stock=14) y agrega producto nuevo
        byte[] editado;
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(exportado));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.getSheet("Productos");
            Row r1 = sheet.getRow(1);
            assertEquals(10.0, r1.getCell(12).getNumericCellValue());
            r1.getCell(7).setCellValue(600.0);
            r1.getCell(8).setCellValue(1000.0);
            r1.createCell(13).setCellValue(14.0);

            Row r2 = sheet.createRow(2);
            r2.createCell(1).setCellValue("SKU-XLS-NEW");
            r2.createCell(2).setCellValue("Producto Excel Nuevo");
            r2.createCell(3).setCellValue("Bebidas ExcelTest");
            r2.createCell(4).setCellValue("Almacén ExcelTest");
            r2.createCell(6).setCellValue("UNIDAD");
            r2.createCell(7).setCellValue(200.0);
            r2.createCell(8).setCellValue(350.0);
            r2.createCell(9).setCellValue("SI");
            r2.createCell(10).setCellValue(1.0);
            r2.createCell(11).setCellValue("SI");
            r2.createCell(13).setCellValue(5.0);
            r2.createCell(14).setCellValue("779888800001");
            wb.write(out);
            editado = out.toByteArray();
        }

        MockMultipartFile archivo = new MockMultipartFile("archivo", "productos.xlsx", xlsxMime, editado);

        // 3. Dry-run: valida sin persistir cambios
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(archivo)
                        .param("soloValidar", "true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.productosACrear").value(1))
                .andExpect(jsonPath("$.productosAActualizar").value(1))
                .andExpect(jsonPath("$.cambiosPrecio").value(1))
                .andExpect(jsonPath("$.ajustesStock").value(2));

        assertEquals(0, new BigDecimal("10.000").compareTo(productoRepository.findById(prodId).orElseThrow().getStockActual()));

        // 4. Importación real y verificación de costo nuevo aplicado antes del ajuste (+4 * $600 = $2400)
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(archivo)
                        .param("soloValidar", "false")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));

        entityManager.flush();

        Producto prodActualizado = productoRepository.findById(prodId).orElseThrow();
        assertEquals(0, new BigDecimal("600.00").compareTo(prodActualizado.getPrecioCompra()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(prodActualizado.getPrecioVenta()));
        assertEquals(0, new BigDecimal("14.000").compareTo(prodActualizado.getStockActual()));
        assertEquals(1, historialPrecioRepository.findByProductoIdOrderByFechaDesc(prodId).size());

        BigDecimal debeAjuste = jdbcClient.sql("""
                        SELECT la.debe
                        FROM public.lineas_asiento la
                        JOIN public.asientos_contables a ON a.id = la.asiento_id
                        JOIN public.movimientos_stock ms ON ms.id = a.movimiento_stock_id
                        WHERE ms.producto_id = :prodId
                          AND ms.motivo = 'Ajuste masivo por Excel'
                          AND la.debe > 0
                        """)
                .param("prodId", prodId)
                .query(BigDecimal.class).single();
        assertEquals(0, new BigDecimal("2400.00").compareTo(debeAjuste));

        mockMvc.perform(get("/api/productos/codigo/779888800001")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productoNombre").value("Producto Excel Nuevo"));

        // 5. Re-importar con stock_actual viejo y nuevo_stock vacío no altera el stock
        byte[] soloPrecio;
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(exportado));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Row r1 = wb.getSheet("Productos").getRow(1);
            r1.getCell(7).setCellValue(600.0);
            r1.getCell(8).setCellValue(1100.0);
            r1.getCell(12).setCellValue(10.0);
            wb.write(out);
            soloPrecio = out.toByteArray();
        }
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(new MockMultipartFile("archivo", "precios.xlsx", xlsxMime, soloPrecio))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        assertEquals(0, new BigDecimal("14.000").compareTo(productoRepository.findById(prodId).orElseThrow().getStockActual()));
        assertEquals(0, new BigDecimal("1100.00").compareTo(productoRepository.findById(prodId).orElseThrow().getPrecioVenta()));

        // 6. Archivo inválido (fracción en UNIDAD) responde 422 sin modificar BD
        byte[] invalido;
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(exportado));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.getSheet("Productos").getRow(1).createCell(13).setCellValue(1.5);
            wb.write(out);
            invalido = out.toByteArray();
        }
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(new MockMultipartFile("archivo", "invalido.xlsx", xlsxMime, invalido))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores[0].columna").value("nuevo_stock"));

        // 7. Reconciliación RN-CON-10 en 0 discrepancias
        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    private Long crearYExtraerId(String token, String url, String json) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(res.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String obtenerAccessTokenAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@agora.local\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }
}