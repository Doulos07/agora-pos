package com.doulos.agora_pos.ventas;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.producto.CrearProductoRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.catalogo.service.RubroService;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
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
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VentasIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private CuentaFondoService cuentaFondoService;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private CajaService cajaService;
    @Autowired private SesionCajaService sesionCajaService;
    @Autowired private MedioPagoService medioPagoService;
    @Autowired private CategoriaService categoriaService;
    @Autowired private RubroService rubroService;
    @Autowired private ProductoService productoService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private MovimientoStockService movimientoStockService;
    @Autowired private ClienteService clienteService;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private EntityManager entityManager;
    @Autowired private ConfiguracionLocalService configuracionLocalService;

    @Test
    @DisplayName("Ciclo HTTP: venta mixta idempotente -> devolución parcial -> bloqueo anulación -> anulación limpia -> RN-CON-10")
    void cicloCompletoVentasYDevoluciones_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local").orElseThrow();

        // Prepara cuentas automáticas, caja con sesión abierta, medios de pago, producto con stock y cliente
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.VENTAS, crearCuenta("4.1.44.01", "Ventas Test", TipoCuentaContable.INGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, crearCuenta("1.1.44.01", "Mercaderías Test", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.CMV, crearCuenta("5.1.44.01", "CMV Test", TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DEUDORES, crearCuenta("1.1.44.02", "Deudores Test", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.AJUSTES_STOCK, crearCuenta("5.1.44.02", "Ajustes Test", TipoCuentaContable.EGRESO));

        Long ccCaja = crearCuenta("1.1.44.03", "Caja Ventas Test", TipoCuentaContable.ACTIVO);
        Long fondoCajaId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(ccCaja, "Fondo Caja Ventas Test", TipoCuentaFondo.EFECTIVO)).id();
        Long cajaId = cajaService.crearCaja(new CrearCajaRequest("Caja Ventas Test", "Salón", fondoCajaId)).id();
        Long sesionId = sesionCajaService.abrirSesion(new CrearSesionCajaRequest(cajaId, BigDecimal.ZERO), admin).id();

        Long medioEfectivoId = medioPagoService.crear(new CrearMedioPagoRequest(
                "Efectivo Ventas Test", null, null, false, true, BigDecimal.ZERO, BigDecimal.ZERO
        )).id();
        Long medioFiadoId = medioPagoService.crear(new CrearMedioPagoRequest(
                "Fiado Ventas Test", null, null, true, false, BigDecimal.ZERO, BigDecimal.ZERO
        )).id();

        Long catId = categoriaService.crear(new CategoriaRequest("Cat Ventas Test")).id();
        Long rubId = rubroService.crear(new RubroRequest("Rubro Ventas Test")).id();
        Long prodId = productoService.crear(new CrearProductoRequest(
                "SKU-VEN-01", "Café 500g", catId, rubId, null, UnidadMedida.UNIDAD,
                new BigDecimal("600.00"), new BigDecimal("1000.00"), true, BigDecimal.ONE, null
        )).id();
        movimientoStockService.registrarAjuste(
                new RegistrarAjusteStockRequest(prodId, DireccionMovimientoStock.ENTRADA, new BigDecimal("10"), "Stock inicial"), admin
        );

        Long clienteId = clienteService.crear(new CrearClienteRequest(
                "38444555", "Sofía Ventas", "221400", null, new BigDecimal("10000.00")
        )).id();

        // 1. Venta de 3u ($3000): $1000 efectivo + $2000 fiado (prueba idempotencia)
        UUID ventaKey = UUID.randomUUID();
        String ventaJson = """
                {
                  "idempotencyKey": "%s",
                  "sesionCajaId": %d,
                  "clienteId": %d,
                  "items": [{"productoId": %d, "cantidad": 3}],
                  "pagos": [
                    {"medioPagoId": %d, "montoBase": 1000.00, "omitirAjuste": false},
                    {"medioPagoId": %d, "montoBase": 2000.00, "omitirAjuste": false}
                  ]
                }
                """.formatted(ventaKey, sesionId, clienteId, prodId, medioEfectivoId, medioFiadoId);

        MvcResult v1 = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ventaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(3000.00))
                .andExpect(jsonPath("$.cajaNombre").value("Caja Ventas Test"))
                .andExpect(jsonPath("$.clienteNombre").value("Sofía Ventas"))
                .andReturn();
        String v1Body = v1.getResponse().getContentAsString();
        Long ventaId = ((Number) JsonPath.read(v1Body, "$.id")).longValue();
        Long ventaItemId = ((Number) JsonPath.read(v1Body, "$.items[0].id")).longValue();

        MvcResult v2 = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ventaJson))
                .andExpect(status().isCreated())
                .andReturn();
        assertEquals(ventaId, ((Number) JsonPath.read(v2.getResponse().getContentAsString(), "$.id")).longValue());

        // 2. Devolución parcial de 1u ($1000) reingresando stock y acreditando a cuenta corriente
        mockMvc.perform(post("/api/devoluciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "ventaId": %d,
                                  "sesionCajaId": %d,
                                  "medioPagoId": %d,
                                  "motivo": "Cambio de producto",
                                  "items": [{"ventaItemId": %d, "cantidad": 1, "reingresaStock": true}]
                                }
                                """.formatted(UUID.randomUUID(), ventaId, sesionId, medioFiadoId, ventaItemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(1000.00));

        // 3. RN-VEN-03: no permite anular la venta porque ya tiene una devolución
        mockMvc.perform(post("/api/ventas/{id}/anular", ventaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Intento con devolución\"}"))
                .andExpect(status().isConflict());

        // 4. Registra segunda venta de 2u en efectivo ($2000) y la anula por completo
        MvcResult ventaAnulable = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "items": [{"productoId": %d, "cantidad": 2}],
                                  "pagos": [{"medioPagoId": %d, "montoBase": 2000.00, "omitirAjuste": false}]
                                }
                                """.formatted(UUID.randomUUID(), sesionId, prodId, medioEfectivoId)))
                .andExpect(status().isCreated())
                .andReturn();
        Long ventaAnulableId = ((Number) JsonPath.read(ventaAnulable.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/api/ventas/{id}/anular", ventaAnulableId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Ticket duplicado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        // 5. Verifica cachés finales (stock: 10-3+1-2+2=8; caja: $1000; cliente: $2000-$1000=$1000) y RN-CON-10
        Producto prodFinal = productoRepository.findById(prodId).orElseThrow();
        assertEquals(0, new BigDecimal("8.000").compareTo(prodFinal.getStockActual()));

        CuentaFondo fondoFinal = cuentaFondoRepository.findById(fondoCajaId).orElseThrow();
        assertEquals(0, new BigDecimal("1000.00").compareTo(fondoFinal.getSaldoActual()));

        Cliente clienteFinal = clienteRepository.findById(clienteId).orElseThrow();
        assertEquals(0, new BigDecimal("1000.00").compareTo(clienteFinal.getSaldo()));

        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    @Test
    @DisplayName("Integración promos + bultos: normaliza pack estándar a 3x2, excluye precioEspecial, suma ítem libre y recargo")
    void ventaConPromosBultosYItemLibre_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local").orElseThrow();

        cuentaAutomaticaService.asignarCuenta(ConceptoContable.VENTAS, crearCuenta("4.1.45.01", "Ventas Promo Test", TipoCuentaContable.INGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, crearCuenta("1.1.45.01", "Mercaderías Promo Test", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.CMV, crearCuenta("5.1.45.01", "CMV Promo Test", TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.AJUSTES_STOCK, crearCuenta("5.1.45.02", "Ajustes Promo Test", TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.RECARGOS_FINANCIEROS, crearCuenta("4.2.45.01", "Recargos Promo Test", TipoCuentaContable.INGRESO));

        Long ccCaja = crearCuenta("1.1.45.02", "Caja Promo Test", TipoCuentaContable.ACTIVO);
        Long ccBanco = crearCuenta("1.1.45.03", "Banco Promo Test", TipoCuentaContable.ACTIVO);
        Long fondoCajaId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(ccCaja, "Fondo Caja Promo", TipoCuentaFondo.EFECTIVO)).id();
        Long fondoBancoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(ccBanco, "Fondo Banco Promo", TipoCuentaFondo.BANCO)).id();
        Long cajaId = cajaService.crearCaja(new CrearCajaRequest("Caja Promo Test", "Salón", fondoCajaId)).id();
        Long sesionId = sesionCajaService.abrirSesion(new CrearSesionCajaRequest(cajaId, BigDecimal.ZERO), admin).id();

        Long medioCreditoId = medioPagoService.crear(new CrearMedioPagoRequest(
                "Crédito 10% Promo", com.doulos.agora_pos.caja.entity.enums.FormaPago.CREDITO, fondoBancoId,
                false, false, new BigDecimal("10.00"), BigDecimal.ZERO
        )).id();

        Long catId = categoriaService.crear(new CategoriaRequest("Cat Promo Test")).id();
        Long rubId = rubroService.crear(new RubroRequest("Rubro Promo Test")).id();
        Long prodId = productoService.crear(new CrearProductoRequest(
                "SKU-PRM-01", "Gaseosa Promo", catId, rubId, null, UnidadMedida.UNIDAD,
                new BigDecimal("500.00"), new BigDecimal("1000.00"), true, BigDecimal.ONE, null
        )).id();
        movimientoStockService.registrarAjuste(
                new RegistrarAjusteStockRequest(prodId, DireccionMovimientoStock.ENTRADA, new BigDecimal("20"), "Stock inicial"), admin
        );

        // Pack estándar x6 sin precioEspecial (participa en 3x2) y pack oferta x6 con precioEspecial (excluido)
        MvcResult codListaRes = mockMvc.perform(post("/api/productos/{id}/codigos", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"7794500001\",\"unidadesPorBulto\":6}"))
                .andExpect(status().isCreated()).andReturn();
        Long codListaId = ((Number) JsonPath.read(codListaRes.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult codOfertaRes = mockMvc.perform(post("/api/productos/{id}/codigos", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"7794500002\",\"unidadesPorBulto\":6,\"precioEspecial\":5000.00}"))
                .andExpect(status().isCreated()).andReturn();
        Long codOfertaId = ((Number) JsonPath.read(codOfertaRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Promo 3x2 vigente sobre la categoría
        mockMvc.perform(post("/api/promociones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"3x2 Gaseosas","tipo":"LLEVA_PAGA","cantidadRequerida":3,"cantidadPaga":2,"categoriaId":%d}
                                """.formatted(catId)))
                .andExpect(status().isCreated());

        // 1 pack lista ($6000 - $2000 3x2 = $4000) + 1 pack oferta ($5000) + 1 libre ($1000) = $10000 (+10% recargo = $11000)
        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "items": [
                                    {"productoId": %d, "productoCodigoId": %d, "cantidad": 1},
                                    {"productoId": %d, "productoCodigoId": %d, "cantidad": 1},
                                    {"descripcion": "Bolsa hielo", "rubroId": %d, "cantidad": 1, "precioUnitario": 1000.00}
                                  ],
                                  "pagos": [
                                    {"medioPagoId": %d, "montoBase": 10000.00, "omitirAjuste": false}
                                  ]
                                }
                                """.formatted(UUID.randomUUID(), sesionId, prodId, codListaId, prodId, codOfertaId, rubId, medioCreditoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(10000.00))
                .andExpect(jsonPath("$.recargoTotal").value(1000.00))
                .andExpect(jsonPath("$.total").value(11000.00))
                .andExpect(jsonPath("$.items[0].descuentoMonto").value(2000.00))
                .andExpect(jsonPath("$.items[1].descuentoMonto").value(0.00));

        // Stock: 20 - 6 - 6 = 8; Banco: $11000; RN-CON-10 = 0 discrepancias
        Producto prodFinal = productoRepository.findById(prodId).orElseThrow();
        assertEquals(0, new BigDecimal("8.000").compareTo(prodFinal.getStockActual()));

        CuentaFondo bancoFinal = cuentaFondoRepository.findById(fondoBancoId).orElseThrow();
        assertEquals(0, new BigDecimal("11000.00").compareTo(bancoFinal.getSaldoActual()));

        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias: " + reporte.discrepancias());
    }

    @Test
    @DisplayName("REP-CON-01: liquida ventas confirmadas por rubro descontando devoluciones y excluyendo anuladas")
    void liquidacionPorRubro_contraPostgresTest_descuentaDevolucionesYExcluyeAnuladas() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local").orElseThrow();

        cuentaAutomaticaService.asignarCuenta(ConceptoContable.VENTAS, crearCuenta("4.1.46.01", "Ventas Rep Test", TipoCuentaContable.INGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.MERCADERIAS, crearCuenta("1.1.46.01", "Mercaderías Rep Test", TipoCuentaContable.ACTIVO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.CMV, crearCuenta("5.1.46.01", "CMV Rep Test", TipoCuentaContable.EGRESO));
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.AJUSTES_STOCK, crearCuenta("5.1.46.02", "Ajustes Rep Test", TipoCuentaContable.EGRESO));

        Long ccCaja = crearCuenta("1.1.46.02", "Caja Rep Test", TipoCuentaContable.ACTIVO);
        Long fondoCajaId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(ccCaja, "Fondo Caja Rep", TipoCuentaFondo.EFECTIVO)).id();
        Long cajaId = cajaService.crearCaja(new CrearCajaRequest("Caja Rep Test", "Salón", fondoCajaId)).id();
        Long sesionId = sesionCajaService.abrirSesion(new CrearSesionCajaRequest(cajaId, BigDecimal.ZERO), admin).id();

        Long medioEfectivoId = medioPagoService.crear(new CrearMedioPagoRequest(
                "Efectivo Rep Test", null, null, false, true, BigDecimal.ZERO, BigDecimal.ZERO
        )).id();

        Long catId = categoriaService.crear(new CategoriaRequest("Cat Rep Test")).id();
        Long rubAlmacenId = rubroService.crear(new RubroRequest("ZZ-Almacén Rep")).id();
        Long rubVerduleriaId = rubroService.crear(new RubroRequest("ZZ-Verdulería Rep")).id();

        Long prodAlmacenId = productoService.crear(new CrearProductoRequest(
                "SKU-REP-01", "Arroz Rep", catId, rubAlmacenId, null, UnidadMedida.UNIDAD,
                new BigDecimal("600.00"), new BigDecimal("1000.00"), true, BigDecimal.ONE, null
        )).id();
        movimientoStockService.registrarAjuste(
                new RegistrarAjusteStockRequest(prodAlmacenId, DireccionMovimientoStock.ENTRADA, new BigDecimal("10"), "Inicial"), admin
        );

        // Venta 1: 3u Almacén ($3000, CMV $1800) + ítem libre Verdulería ($500, CMV $0)
        MvcResult v1 = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "items": [
                                    {"productoId": %d, "cantidad": 3},
                                    {"descripcion": "Papa 1kg", "rubroId": %d, "cantidad": 1, "precioUnitario": 500.00}
                                  ],
                                  "pagos": [{"medioPagoId": %d, "montoBase": 3500.00, "omitirAjuste": false}]
                                }
                                """.formatted(UUID.randomUUID(), sesionId, prodAlmacenId, rubVerduleriaId, medioEfectivoId)))
                .andExpect(status().isCreated()).andReturn();
        Long venta1Id = ((Number) JsonPath.read(v1.getResponse().getContentAsString(), "$.id")).longValue();
        Long itemAlmacenId = ((Number) JsonPath.read(v1.getResponse().getContentAsString(), "$.items[0].id")).longValue();

        // Devolución 1u Almacén con reingresaStock=true (-$1000 venta, -$600 CMV)
        mockMvc.perform(post("/api/devoluciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "ventaId": %d,
                                  "sesionCajaId": %d,
                                  "medioPagoId": %d,
                                  "motivo": "Cambio",
                                  "items": [{"ventaItemId": %d, "cantidad": 1, "reingresaStock": true}]
                                }
                                """.formatted(UUID.randomUUID(), venta1Id, sesionId, medioEfectivoId, itemAlmacenId)))
                .andExpect(status().isCreated());

        // Devolución 1u Almacén con reingresaStock=false (-$1000 venta, sin revertir CMV)
        mockMvc.perform(post("/api/devoluciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "ventaId": %d,
                                  "sesionCajaId": %d,
                                  "medioPagoId": %d,
                                  "motivo": "Roto",
                                  "items": [{"ventaItemId": %d, "cantidad": 1, "reingresaStock": false}]
                                }
                                """.formatted(UUID.randomUUID(), venta1Id, sesionId, medioEfectivoId, itemAlmacenId)))
                .andExpect(status().isCreated());

        // Venta 2 anulada: no debe computar en la liquidación
        MvcResult v2 = mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "sesionCajaId": %d,
                                  "items": [{"productoId": %d, "cantidad": 2}],
                                  "pagos": [{"medioPagoId": %d, "montoBase": 2000.00, "omitirAjuste": false}]
                                }
                                """.formatted(UUID.randomUUID(), sesionId, prodAlmacenId, medioEfectivoId)))
                .andExpect(status().isCreated()).andReturn();
        Long venta2Id = ((Number) JsonPath.read(v2.getResponse().getContentAsString(), "$.id")).longValue();
        mockMvc.perform(post("/api/ventas/{id}/anular", venta2Id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Anulada rep\"}"))
                .andExpect(status().isOk());

        entityManager.flush();
        LocalDate hoy = LocalDate.now(configuracionLocalService.obtenerZonaHoraria());

        // Almacén: $3000 - $2000 = $1000 netas, CMV = $1800 - $600 = $1200, margen = -$200; Verdulería: $500 netas
        mockMvc.perform(get("/api/reportes/ventas/liquidacion-rubros")
                        .header("Authorization", "Bearer " + token)
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rubros[?(@.rubroNombre == 'ZZ-Almacén Rep')].ventasBrutas").value(org.hamcrest.Matchers.contains(3000.0)))
                .andExpect(jsonPath("$.rubros[?(@.rubroNombre == 'ZZ-Almacén Rep')].devoluciones").value(org.hamcrest.Matchers.contains(2000.0)))
                .andExpect(jsonPath("$.rubros[?(@.rubroNombre == 'ZZ-Almacén Rep')].ventasNetas").value(org.hamcrest.Matchers.contains(1000.0)))
                .andExpect(jsonPath("$.rubros[?(@.rubroNombre == 'ZZ-Almacén Rep')].cmvNeto").value(org.hamcrest.Matchers.contains(1200.0)))
                .andExpect(jsonPath("$.rubros[?(@.rubroNombre == 'ZZ-Verdulería Rep')].ventasNetas").value(org.hamcrest.Matchers.contains(500.0)));
    }

    private Long crearCuenta(String codigo, String nombre, TipoCuentaContable tipo) {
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