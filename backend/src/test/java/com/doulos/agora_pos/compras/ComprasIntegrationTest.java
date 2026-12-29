package com.doulos.agora_pos.compras;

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
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.repository.ProveedorRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ComprasIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoriaService categoriaService;
    @Autowired private RubroService rubroService;
    @Autowired private ProductoService productoService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private ProveedorRepository proveedorRepository;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private CuentaFondoService cuentaFondoService;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Ciclo HTTP: proveedor -> compra idempotente -> pago parcial/total -> anulación -> RN-CON-10")
    void cicloCompletoComprasYProveedores_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // Prepara cuentas automáticas, fondo bancario y producto
        Long ccMercaderias = crearCuentaContable("1.1.66.01", "Mercaderías Compras Test", TipoCuentaContable.ACTIVO);
        Long ccProveedores = crearCuentaContable("2.1.66.01", "Proveedores Compras Test", TipoCuentaContable.PASIVO);
        Long ccBanco = crearCuentaContable("1.1.66.02", "Banco Compras Test", TipoCuentaContable.ACTIVO);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, ccMercaderias);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.PROVEEDORES, ccProveedores);

        Long fondoBancoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                ccBanco, "Banco Compras Test", TipoCuentaFondo.BANCO
        )).id();

        Long catId = categoriaService.crear(new CategoriaRequest("Cat Compras Test")).id();
        Long rubId = rubroService.crear(new RubroRequest("Rubro Compras Test")).id();
        Long prodId = productoService.crear(new CrearProductoRequest(
                "SKU-COMP-1", "Aceite 900ml", catId, rubId, null, UnidadMedida.UNIDAD,
                new BigDecimal("400.00"), new BigDecimal("700.00"), true, BigDecimal.ONE, null
        )).id();

        // 1. Crea proveedor vía HTTP
        MvcResult provRes = mockMvc.perform(post("/api/proveedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razonSocial": "Mayorista Test SRL",
                                  "cuit": "30716666668",
                                  "telefono": "2214660000"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long provId = ((Number) JsonPath.read(provRes.getResponse().getContentAsString(), "$.id")).longValue();

        // 2. Registra compra de 2 bultos x 6u = 12u a $450 = $5400 y valida idempotencia
        UUID compraKey = UUID.randomUUID();
        String compraJson = """
                {
                  "idempotencyKey": "%s",
                  "proveedorId": %d,
                  "nroComprobante": "FAC-A-0001-00000010",
                  "items": [
                    {"productoId": %d, "cantidadBultos": 2, "unidadesPorBulto": 6, "costoUnitario": 450.0000}
                  ]
                }
                """.formatted(compraKey, provId, prodId);

        MvcResult c1 = mockMvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"))
                .andExpect(jsonPath("$.estadoPago").value("PENDIENTE"))
                .andReturn();
        Long compraId = ((Number) JsonPath.read(c1.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult c2 = mockMvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson))
                .andExpect(status().isCreated())
                .andReturn();
        assertEquals(compraId, ((Number) JsonPath.read(c2.getResponse().getContentAsString(), "$.id")).longValue());

        // RN-COM-01: rechaza mismo comprobante con distinta idempotencyKey
        mockMvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson.replace(compraKey.toString(), UUID.randomUUID().toString())))
                .andExpect(status().isConflict());

        // 3. Registra pago parcial ($2400 -> PARCIAL) y bloquea anulación (RN-COM-04) y baja proveedor (RN-COM-07)
        mockMvc.perform(post("/api/compras/{id}/pagos", compraId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "cuentaFondoId": %d,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 2400.00,
                                  "comprobantePago": "TRF-01"
                                }
                                """.formatted(UUID.randomUUID(), fondoBancoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoPagoCompra").value("PARCIAL"));

        mockMvc.perform(post("/api/compras/{id}/anular", compraId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Intento con pago\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/proveedores/{id}/desactivar", provId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        // 4. Cancela el saldo restante ($3000 -> PAGADO)
        mockMvc.perform(post("/api/compras/{id}/pagos", compraId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "cuentaFondoId": %d,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 3000.00,
                                  "comprobantePago": "TRF-02"
                                }
                                """.formatted(UUID.randomUUID(), fondoBancoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoPagoCompra").value("PAGADO"));

        // 5. Registra una segunda compra pendiente y la anula (revierte stock, deuda y contra-asiento)
        MvcResult compraAnulable = mockMvc.perform(post("/api/compras")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "proveedorId": %d,
                                  "nroComprobante": "FAC-A-0001-00000011",
                                  "items": [
                                    {"productoId": %d, "cantidadBultos": 1, "unidadesPorBulto": 6, "costoUnitario": 450.0000}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), provId, prodId)))
                .andExpect(status().isCreated())
                .andReturn();
        Long compraAnulableId = ((Number) JsonPath.read(compraAnulable.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/api/compras/{id}/anular", compraAnulableId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Factura mal cargada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        // Verifica stock final (12u), precioCompra actualizado ($450) y saldo proveedor ($0)
        Producto producto = productoRepository.findById(prodId).orElseThrow();
        assertEquals(0, new BigDecimal("12.000").compareTo(producto.getStockActual()));
        assertEquals(0, new BigDecimal("450.00").compareTo(producto.getPrecioCompra()));

        Proveedor proveedor = proveedorRepository.findById(provId).orElseThrow();
        assertEquals(0, BigDecimal.ZERO.compareTo(proveedor.getSaldo()));

        // 6. RN-CON-10 en 0 discrepancias
        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    private Long crearCuentaContable(String codigo, String nombre, TipoCuentaContable tipo) {
        return cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, codigo, nombre, tipo, true)
        ).id();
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