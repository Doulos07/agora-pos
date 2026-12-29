package com.doulos.agora_pos.stock;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.producto.CrearProductoRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.catalogo.service.RubroService;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StockIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoriaService categoriaService;
    @Autowired private RubroService rubroService;
    @Autowired private ProductoService productoService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private JdbcClient jdbcClient;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Ciclo HTTP: ajuste ENTRADA -> merma SALIDA -> kardex -> RN-CON-10 en 0 discrepancias")
    void cicloCompletoStock_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Long prodId = prepararEscenarioStock("SKU-STK-01");

        // 1. Ajuste ENTRADA de 10u
        mockMvc.perform(post("/api/stock/ajustes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productoId": %d,
                                  "direccion": "ENTRADA",
                                  "cantidad": 10,
                                  "motivo": "Inventario inicial"
                                }
                                """.formatted(prodId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("AJUSTE"))
                .andExpect(jsonPath("$.direccion").value("ENTRADA"));

        // 2. Merma SALIDA de 2u
        mockMvc.perform(post("/api/stock/mermas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productoId": %d,
                                  "cantidad": 2,
                                  "motivo": "Envase vencido"
                                }
                                """.formatted(prodId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("MERMA"));

        // 3. Consulta kardex (2 movimientos) y verifica stock cacheado = 8.000
        mockMvc.perform(get("/api/stock/productos/{id}", prodId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        Producto producto = productoRepository.findById(prodId).orElseThrow();
        assertEquals(0, new BigDecimal("8.000").compareTo(producto.getStockActual()));

        // 4. RN-CON-10 en 0 discrepancias
        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    @Test
    @DisplayName("Trigger PostgreSQL: impide modificar movimientos_stock ya registrados")
    void triggerInmutabilidad_impideUpdateEnKardex() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Long prodId = prepararEscenarioStock("SKU-STK-TRIG");

        MvcResult res = mockMvc.perform(post("/api/stock/ajustes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productoId": %d,
                                  "direccion": "ENTRADA",
                                  "cantidad": 5,
                                  "motivo": "Alta trigger"
                                }
                                """.formatted(prodId)))
                .andExpect(status().isCreated())
                .andReturn();
        Long movId = ((Number) JsonPath.read(res.getResponse().getContentAsString(), "$.id")).longValue();
        entityManager.flush();

        assertThrows(DataAccessException.class, () ->
                jdbcClient.sql("UPDATE public.movimientos_stock SET cantidad = 99 WHERE id = :id")
                        .param("id", movId)
                        .update()
        );
    }

    private Long prepararEscenarioStock(String sku) {
        Long ccMerc = cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, "1.1.55." + sku.hashCode() % 100, "Mercaderías " + sku, TipoCuentaContable.ACTIVO, true)
        ).id();
        Long ccAjuste = cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, "5.1.55." + sku.hashCode() % 100, "Ajustes " + sku, TipoCuentaContable.EGRESO, true)
        ).id();
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, ccMerc);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.AJUSTES_STOCK, ccAjuste);

        Long catId = categoriaService.crear(new CategoriaRequest("Cat " + sku)).id();
        Long rubId = rubroService.crear(new RubroRequest("Rubro " + sku)).id();
        return productoService.crear(new CrearProductoRequest(
                sku, "Producto " + sku, catId, rubId, null, UnidadMedida.UNIDAD,
                new BigDecimal("500.00"), new BigDecimal("800.00"), true, BigDecimal.ONE, null
        )).id();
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