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
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CuentaFondoCrearDTO;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
        Long fondoCajaId = cuentaFondoService.crearCuenta(new CuentaFondoCrearDTO(ccCaja, "Fondo Caja Ventas Test", TipoCuentaFondo.EFECTIVO)).id();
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
                new BigDecimal("600.00"), new BigDecimal("1000.00"), true, BigDecimal.ONE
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