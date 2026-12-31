package com.doulos.agora_pos.pedidos;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PedidoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcClient jdbcClient;

    @Test
    @DisplayName("Ciclo completo pedido: reservar stock -> idempotencia -> LISTO -> facturar en POS sin doble baja -> reconciliación OK")
    void pedido_reservarYFacturarEnPos_noDescuentaStockDosVeces() throws Exception {
        String token = obtenerTokenAdmin();
        Escenario e = prepararEscenario(token, "PED1");

        UUID idemKey = UUID.randomUUID();
        // 1. Crea pedido por 4 unidades (stock pasa de 10 a 6)
        MvcResult crearRes = mockMvc.perform(post("/api/pedidos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "nota": "Retira a la tarde",
                                  "items": [{"productoId": %d, "cantidad": 4.000}]
                                }
                                """.formatted(idemKey, e.clienteId(), e.productoId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.nota").value("Retira a la tarde"))
                .andExpect(jsonPath("$.items[0].cantidad").value(4.0))
                .andReturn();
        Long pedidoId = ((Number) JsonPath.read(crearRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Replay idempotente: mismo ID, no reserva doble
        mockMvc.perform(post("/api/pedidos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "nota": "Retira a la tarde",
                                  "items": [{"productoId": %d, "cantidad": 4.000}]
                                }
                                """.formatted(idemKey, e.clienteId(), e.productoId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(pedidoId));

        assertStock(e.productoId(), "6.000");

        // Rechaza producto duplicado en un nuevo pedido
        mockMvc.perform(post("/api/pedidos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "items": [
                                    {"productoId": %d, "cantidad": 1.000},
                                    {"productoId": %d, "cantidad": 1.000}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), e.clienteId(), e.productoId(), e.productoId())))
                .andExpect(status().isUnprocessableContent());

        // 2. Marca LISTO manteniendo la reserva
        mockMvc.perform(patch("/api/pedidos/{id}/listo", pedidoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LISTO"));
        assertStock(e.productoId(), "6.000");

        // 3. Rechaza venta con cliente distinto al del pedido
        Long otroClienteId = postYExtraerId(token, "/api/clientes", """
                {"dni": "39991234", "nombreCompleto": "Otro Cliente PED1", "telefono": "2215999", "limiteCredito": 0}
                """);
        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "clienteId": %d,
                                  "pedidoId": %d,
                                  "items": [{"productoId": %d, "cantidad": 4.000}],
                                  "pagos": [{"medioPagoId": %d, "montoBase": 4000.00, "omitirAjuste": false}]
                                }
                                """.formatted(UUID.randomUUID(), e.sesionId(), otroClienteId, pedidoId, e.productoId(), e.medioEfectivoId())))
                .andExpect(status().isUnprocessableContent());

        // 4. Factura en POS: libera 4 y vende 4 (stock sigue en 6, NO baja a 2)
        MvcResult ventaRes = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "clienteId": %d,
                                  "pedidoId": %d,
                                  "items": [{"productoId": %d, "cantidad": 4.000}],
                                  "pagos": [{"medioPagoId": %d, "montoBase": 4000.00, "omitirAjuste": false}]
                                }
                                """.formatted(UUID.randomUUID(), e.sesionId(), e.clienteId(), pedidoId, e.productoId(), e.medioEfectivoId())))
                .andExpect(status().isCreated())
                .andReturn();
        Long ventaId = ((Number) JsonPath.read(ventaRes.getResponse().getContentAsString(), "$.id")).longValue();

        entityManager.flush();
        entityManager.clear();

        assertStock(e.productoId(), "6.000");

        mockMvc.perform(get("/api/pedidos/{id}", pedidoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"))
                .andExpect(jsonPath("$.ventaId").value(ventaId));

        // Rechaza cancelar o volver a facturar un pedido ENTREGADO
        mockMvc.perform(post("/api/pedidos/{id}/cancelar", pedidoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Tarde\"}"))
                .andExpect(status().isConflict());

        assertTrue(reconciliacionService.ejecutarAhora().consistente());
    }

    @Test
    @DisplayName("Cancelar pedido libera el stock reservado y mantiene reconciliación consistente")
    void pedido_cancelar_liberaStockReservado() throws Exception {
        String token = obtenerTokenAdmin();
        Escenario e = prepararEscenario(token, "PED2");

        Long pedidoId = postYExtraerId(token, "/api/pedidos", """
                {
                  "idempotencyKey": "%s",
                  "clienteId": %d,
                  "items": [{"productoId": %d, "cantidad": 3.000}]
                }
                """.formatted(UUID.randomUUID(), e.clienteId(), e.productoId()));
        assertStock(e.productoId(), "7.000");

        mockMvc.perform(post("/api/pedidos/{id}/cancelar", pedidoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\": \"Cliente desistió\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"))
                .andExpect(jsonPath("$.motivoCancelacion").value("Cliente desistió"));

        entityManager.flush();
        entityManager.clear();

        assertStock(e.productoId(), "10.000");
        assertTrue(reconciliacionService.ejecutarAhora().consistente());
    }

    private Escenario prepararEscenario(String token, String tag) throws Exception {
        Long ccCaja = crearCuenta("1.1.95." + tag + ".1", "Caja " + tag, TipoCuentaContable.ACTIVO);
        Long ccCapital = crearCuenta("3.95." + tag + ".1", "Capital " + tag, TipoCuentaContable.PATRIMONIO_NETO);
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.VENTAS, crearCuenta("4.1.95." + tag + ".1", "Ventas " + tag, TipoCuentaContable.INGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, crearCuenta("1.1.95." + tag + ".2", "Mercaderias " + tag, TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.CMV, crearCuenta("5.1.95." + tag + ".1", "CMV " + tag, TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.PROVEEDORES, crearCuenta("2.1.95." + tag + ".1", "Proveedores " + tag, TipoCuentaContable.PASIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DEUDORES, crearCuenta("1.1.95." + tag + ".3", "Deudores " + tag, TipoCuentaContable.ACTIVO));

        Long fondoCajaId = postYExtraerId(token, "/api/contabilidad/cuentas-fondo", """
                {"cuentaContableId": %d, "nombre": "Fondo Caja %s", "tipo": "EFECTIVO"}
                """.formatted(ccCaja, tag));
        Long cajaId = postYExtraerId(token, "/api/cajas", """
                {"nombre": "Caja %s", "ubicacion": "Salón", "cuentaFondoId": %d}
                """.formatted(tag, fondoCajaId));
        Long sesionId = postYExtraerId(token, "/api/sesiones-caja/abrir", """
                {"cajaId": %d, "montoInicial": 0.00}
                """.formatted(cajaId));
        Long medioEfectivoId = postYExtraerId(token, "/api/medios-pago", """
                {"nombre": "Efectivo %s", "esCuentaCorriente": false, "usaFondoCaja": true, "recargoPorcentaje": 0.00, "descuentoPorcentaje": 0.00}
                """.formatted(tag));

        postYExtraerId(token, "/api/movimientos-fondo", """
                {
                  "idempotencyKey": "%s",
                  "tipo": "APORTE",
                  "cuentaFondoDestinoId": %d,
                  "cuentaContableContrapartidaId": %d,
                  "monto": 5000.00,
                  "motivo": "Inicial %s"
                }
                """.formatted(UUID.randomUUID(), fondoCajaId, ccCapital, tag));

        Long catId = postYExtraerId(token, "/api/categorias", "{\"nombre\": \"Cat " + tag + "\"}");
        Long rubId = postYExtraerId(token, "/api/rubros", "{\"nombre\": \"Rubro " + tag + "\"}");
        Long prodId = postYExtraerId(token, "/api/productos", """
                {
                  "sku": "SKU-%s-01",
                  "nombre": "Producto %s",
                  "categoriaId": %d,
                  "rubroId": %d,
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 500.00,
                  "precioVenta": 1000.00,
                  "controlaStock": true,
                  "stockMinimo": 2.000
                }
                """.formatted(tag, tag, catId, rubId));
        Long provId = postYExtraerId(token, "/api/proveedores", """
                {"razonSocial": "Prov %s SRL", "cuit": "3071950%s", "telefono": "22149500"}
                """.formatted(tag, tag.equals("PED1") ? "0001" : "0002"));
        postYExtraerId(token, "/api/compras", """
                {
                  "idempotencyKey": "%s",
                  "proveedorId": %d,
                  "nroComprobante": "FAC-%s-01",
                  "items": [{"productoId": %d, "cantidadBultos": 1, "unidadesPorBulto": 10, "costoUnitario": 500.0000}]
                }
                """.formatted(UUID.randomUUID(), provId, tag, prodId));
        Long clienteId = postYExtraerId(token, "/api/clientes", """
                {"dni": "%s", "nombreCompleto": "Cliente %s", "telefono": "221500", "limiteCredito": 10000.00}
                """.formatted(tag.equals("PED1") ? "38950001" : "38950002", tag));

        return new Escenario(sesionId, medioEfectivoId, prodId, clienteId);
    }

    private void assertStock(Long productoId, String esperado) {
        entityManager.flush();
        BigDecimal actual = jdbcClient.sql("SELECT stock_actual FROM public.productos WHERE id = :id")
                .param("id", productoId)
                .query(BigDecimal.class)
                .single();
        assertEquals(0, new BigDecimal(esperado).compareTo(actual),
                () -> "Stock esperado " + esperado + " pero fue " + actual);
    }

    private Long crearCuenta(String codigo, String nombre, TipoCuentaContable tipo) {
        return cuentaContableService.crearCuentaContable(
                new CuentaContableRequest(null, codigo, nombre, tipo, true)
        ).id();
    }

    private String obtenerTokenAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@agora.local", "password": "password"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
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

    private record Escenario(Long sesionId, Long medioEfectivoId, Long productoId, Long clienteId) {}
}
