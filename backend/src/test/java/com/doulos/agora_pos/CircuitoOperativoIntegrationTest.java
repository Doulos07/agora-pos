package com.doulos.agora_pos;

import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CircuitoOperativoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ProveedorRepository proveedorRepository;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("E2E completo: fondeo -> compra/pago -> venta mixta -> devolución -> cobro -> cierre -> RN-CON-10")
    void circuitoOperativoCompleto_viaHttpYJwt_mantieneConsistenciaTotal() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // 1. Prepara cuentas contables y automáticas del circuito
        Long ccCaja = crearCuenta("1.1.90.01", "Caja E2E", TipoCuentaContable.ACTIVO);
        Long ccBanco = crearCuenta("1.1.90.02", "Banco E2E", TipoCuentaContable.ACTIVO);
        Long ccCapital = crearCuenta("3.90.01", "Capital E2E", TipoCuentaContable.PATRIMONIO_NETO);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.VENTAS, crearCuenta("4.1.90.01", "Ventas E2E", TipoCuentaContable.INGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, crearCuenta("1.1.90.03", "Mercaderías E2E", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.CMV, crearCuenta("5.1.90.01", "CMV E2E", TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DEUDORES, crearCuenta("1.1.90.04", "Deudores E2E", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.PROVEEDORES, crearCuenta("2.1.90.01", "Proveedores E2E", TipoCuentaContable.PASIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DIFERENCIA_CAJA, crearCuenta("5.1.90.02", "Diferencia Caja E2E", TipoCuentaContable.EGRESO));

        // 2. Crea fondos, caja física, sesión abierta y medios de pago
        Long fondoCajaId = postYExtraerId(token, "/api/contabilidad/cuentas-fondo", """
                {"cuentaContableId": %d, "nombre": "Fondo Caja E2E", "tipo": "EFECTIVO"}
                """.formatted(ccCaja));
        Long fondoBancoId = postYExtraerId(token, "/api/contabilidad/cuentas-fondo", """
                {"cuentaContableId": %d, "nombre": "Fondo Banco E2E", "tipo": "BANCO"}
                """.formatted(ccBanco));
        Long cajaId = postYExtraerId(token, "/api/cajas", """
                {"nombre": "Caja E2E", "ubicacion": "Salón", "cuentaFondoId": %d}
                """.formatted(fondoCajaId));
        Long sesionId = postYExtraerId(token, "/api/sesiones-caja/abrir", """
                {"cajaId": %d, "montoInicial": 0.00}
                """.formatted(cajaId));

        Long medioEfectivoId = postYExtraerId(token, "/api/medios-pago", """
                {"nombre": "Efectivo E2E", "esCuentaCorriente": false, "usaFondoCaja": true, "recargoPorcentaje": 0.00, "descuentoPorcentaje": 0.00}
                """);
        Long medioFiadoId = postYExtraerId(token, "/api/medios-pago", """
                {"nombre": "Fiado E2E", "esCuentaCorriente": true, "usaFondoCaja": false, "recargoPorcentaje": 0.00, "descuentoPorcentaje": 0.00}
                """);

        // 3. Fondeo inicial: $1.000 en caja y $10.000 en banco
        postYExtraerId(token, "/api/movimientos-fondo", """
                {
                  "idempotencyKey": "%s",
                  "tipo": "APORTE",
                  "cuentaFondoDestinoId": %d,
                  "cuentaContableContrapartidaId": %d,
                  "monto": 1000.00,
                  "motivo": "Cambio inicial E2E"
                }
                """.formatted(UUID.randomUUID(), fondoCajaId, ccCapital));

        postYExtraerId(token, "/api/movimientos-fondo", """
                {
                  "idempotencyKey": "%s",
                  "tipo": "APORTE",
                  "cuentaFondoDestinoId": %d,
                  "cuentaContableContrapartidaId": %d,
                  "monto": 10000.00,
                  "motivo": "Capital bancario E2E"
                }
                """.formatted(UUID.randomUUID(), fondoBancoId, ccCapital));

        // 4. Catálogo, proveedor, compra (10u x $500 = $5.000) y pago total desde banco
        Long catId = postYExtraerId(token, "/api/categorias", "{\"nombre\": \"Cat E2E\"}");
        Long rubId = postYExtraerId(token, "/api/rubros", "{\"nombre\": \"Rubro E2E\"}");
        Long prodId = postYExtraerId(token, "/api/productos", """
                {
                  "sku": "SKU-E2E-01",
                  "nombre": "Yerba E2E 1kg",
                  "categoriaId": %d,
                  "rubroId": %d,
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 500.00,
                  "precioVenta": 1000.00,
                  "controlaStock": true,
                  "stockMinimo": 2.000
                }
                """.formatted(catId, rubId));
        Long provId = postYExtraerId(token, "/api/proveedores", """
                {"razonSocial": "Distribuidora E2E SRL", "cuit": "30719000008", "telefono": "2214900000"}
                """);

        Long compraId = postYExtraerId(token, "/api/compras", """
                {
                  "idempotencyKey": "%s",
                  "proveedorId": %d,
                  "nroComprobante": "FAC-E2E-0001",
                  "items": [{"productoId": %d, "cantidadBultos": 1, "unidadesPorBulto": 10, "costoUnitario": 500.0000}]
                }
                """.formatted(UUID.randomUUID(), provId, prodId));

        mockMvc.perform(post("/api/compras/{id}/pagos", compraId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "cuentaFondoId": %d,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 5000.00,
                                  "comprobantePago": "TRF-E2E-01"
                                }
                                """.formatted(UUID.randomUUID(), fondoBancoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estadoPagoCompra").value("PAGADO"));

        // 5. Cliente y venta mixta: 4u ($4.000) = $1.500 efectivo + $2.500 fiado
        Long clienteId = postYExtraerId(token, "/api/clientes", """
                {"dni": "38900111", "nombreCompleto": "Lucía E2E", "telefono": "221500", "limiteCredito": 10000.00}
                """);

        MvcResult ventaRes = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "clienteId": %d,
                                  "items": [{"productoId": %d, "cantidad": 4}],
                                  "pagos": [
                                    {"medioPagoId": %d, "montoBase": 1500.00, "omitirAjuste": false},
                                    {"medioPagoId": %d, "montoBase": 2500.00, "omitirAjuste": false}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), sesionId, clienteId, prodId, medioEfectivoId, medioFiadoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(4000.00))
                .andReturn();
        String ventaBody = ventaRes.getResponse().getContentAsString();
        Long ventaId = ((Number) JsonPath.read(ventaBody, "$.id")).longValue();
        Long ventaItemId = ((Number) JsonPath.read(ventaBody, "$.items[0].id")).longValue();

        // 6. Devolución parcial de 1u ($1.000) reingresando stock y acreditando fiado
        mockMvc.perform(post("/api/devoluciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "ventaId": %d,
                                  "sesionCajaId": %d,
                                  "medioPagoId": %d,
                                  "motivo": "Devolución parcial E2E",
                                  "items": [{"ventaItemId": %d, "cantidad": 1, "reingresaStock": true}]
                                }
                                """.formatted(UUID.randomUUID(), ventaId, sesionId, medioFiadoId, ventaItemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(1000.00));

        // 7. Cobro del saldo restante del cliente ($1.500) en efectivo dentro de la sesión
        mockMvc.perform(post("/api/cobros-cliente")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "cuentaFondoId": %d,
                                  "formaPago": "EFECTIVO",
                                  "monto": 1500.00,
                                  "comprobantePago": "REC-E2E-01"
                                }
                                """.formatted(UUID.randomUUID(), clienteId, fondoCajaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoClienteResultante").value(0.00));

        // 8. Cierre de sesión: esperado $4.000 ($1000 + $1500 + $1500), declarado $3.980 -> faltante -$20
        mockMvc.perform(post("/api/sesiones-caja/{id}/cerrar", sesionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"efectivoDeclarado\": 3980.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"));

        MvcResult adminArqueo = mockMvc.perform(get("/api/sesiones-caja/{id}", sesionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertJsonDecimal(adminArqueo.getResponse().getContentAsString(), "$.efectivoEsperado", "4000.00");
        assertJsonDecimal(adminArqueo.getResponse().getContentAsString(), "$.diferencia", "-20.00");

        // 9. Verifica saldos finales cacheados y reconciliación RN-CON-10 en 0 discrepancias
        CuentaFondo fondoCajaFinal = cuentaFondoRepository.findById(fondoCajaId).orElseThrow();
        CuentaFondo fondoBancoFinal = cuentaFondoRepository.findById(fondoBancoId).orElseThrow();
        Producto prodFinal = productoRepository.findById(prodId).orElseThrow();
        Cliente clienteFinal = clienteRepository.findById(clienteId).orElseThrow();
        Proveedor provFinal = proveedorRepository.findById(provId).orElseThrow();

        assertEquals(0, new BigDecimal("3980.00").compareTo(fondoCajaFinal.getSaldoActual()));
        assertEquals(0, new BigDecimal("5000.00").compareTo(fondoBancoFinal.getSaldoActual()));
        assertEquals(0, new BigDecimal("7.000").compareTo(prodFinal.getStockActual()));
        assertEquals(0, BigDecimal.ZERO.compareTo(clienteFinal.getSaldo()));
        assertEquals(0, BigDecimal.ZERO.compareTo(provFinal.getSaldo()));

        entityManager.flush();
        mockMvc.perform(post("/api/contabilidad/reconciliacion/ejecutar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consistente").value(true))
                .andExpect(jsonPath("$.totalDiscrepancias").value(0));
    }

    private Long crearCuenta(String codigo, String nombre, TipoCuentaContable tipo) {
        return cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, codigo, nombre, tipo, true)
        ).id();
    }

    private Long postYExtraerId(String token, String url, String json) throws Exception {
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

    private void assertJsonDecimal(String json, String path, String esperado) {
        Object valor = JsonPath.read(json, path);
        assertNotNull(valor, "Campo nulo en " + path);
        assertEquals(0, new BigDecimal(esperado).compareTo(new BigDecimal(valor.toString())),
                () -> "En " + path + " esperaba " + esperado + " pero fue " + valor);
    }
}