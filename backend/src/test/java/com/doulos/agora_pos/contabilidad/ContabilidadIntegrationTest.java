package com.doulos.agora_pos.contabilidad;

import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.hamcrest.Matchers;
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
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContabilidadIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private JdbcClient jdbcClient;
    @Autowired private ConfiguracionLocalService configuracionLocalService;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Ciclo HTTP: plan de cuentas -> fondo 1:1 -> bloqueo submayor -> asiento manual -> RN-CON-10")
    void cicloCompletoContabilidad_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // 1. Crea cuentas contables de prueba (ACTIVO, PATRIMONIO_NETO y submayor MERCADERIAS)
        Long cuentaFondoContableId = crearCuentaContable(token, "1.1.88.01", "Caja Fuerte Test", "ACTIVO");
        Long cuentaCapitalId = crearCuentaContable(token, "3.88.01", "Capital Test", "PATRIMONIO_NETO");
        Long cuentaMercaderiasId = crearCuentaContable(token, "1.1.88.02", "Mercaderías Test", "ACTIVO");

        // 2. Crea CuentaFondo y valida RN-CON-08 (1 a 1 con cuenta contable)
        MvcResult fondoRes = mockMvc.perform(post("/api/contabilidad/cuentas-fondo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cuentaContableId": %d,
                                  "nombre": "Caja Fuerte Test",
                                  "tipo": "EFECTIVO"
                                }
                                """.formatted(cuentaFondoContableId)))
                .andExpect(status().isCreated())
                .andReturn();
        Long fondoId = ((Number) JsonPath.read(fondoRes.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(post("/api/contabilidad/cuentas-fondo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cuentaContableId": %d,
                                  "nombre": "Fondo Duplicado",
                                  "tipo": "EFECTIVO"
                                }
                                """.formatted(cuentaFondoContableId)))
                .andExpect(status().isConflict());

        // 3. Asigna MERCADERIAS como cuenta automática y valida bloqueo de asientos manuales
        mockMvc.perform(put("/api/contabilidad/cuentas-automaticas/MERCADERIAS")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cuentaContableId\": " + cuentaMercaderiasId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentaContableId").value(cuentaMercaderiasId));

        mockMvc.perform(post("/api/contabilidad/asientos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Intento sobre submayor",
                                  "lineas": [
                                    {"cuentaContableId": %d, "debe": 200.00, "haber": 0},
                                    {"cuentaContableId": %d, "debe": 0, "haber": 200.00}
                                  ]
                                }
                                """.formatted(cuentaMercaderiasId, cuentaCapitalId)))
                .andExpect(status().isConflict());

        // 4. Registra asiento manual válido que acredita el fondo y verifica saldo + RN-CON-10
        mockMvc.perform(post("/api/contabilidad/asientos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Aporte inicial tesorería",
                                  "lineas": [
                                    {"cuentaContableId": %d, "debe": 2500.00, "haber": 0},
                                    {"cuentaContableId": %d, "debe": 0, "haber": 2500.00}
                                  ]
                                }
                                """.formatted(cuentaFondoContableId, cuentaCapitalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lineas.length()").value(2));

        CuentaFondo fondo = cuentaFondoRepository.findById(fondoId).orElseThrow();
        assertEquals(0, new BigDecimal("2500.00").compareTo(fondo.getSaldoActual()));

        // 5. Bloquea desactivar la cuenta contable mientras siga vinculada a un fondo activo
        mockMvc.perform(delete("/api/contabilidad/cuentas-contable/{id}", cuentaFondoContableId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        // 6. Ejecuta reconciliación vía HTTP y valida 0 discrepancias
        entityManager.flush();
        mockMvc.perform(post("/api/contabilidad/reconciliacion/ejecutar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consistente").value(true))
                .andExpect(jsonPath("$.totalDiscrepancias").value(0));
    }

    @Test
    @DisplayName("Trigger PostgreSQL: impide modificar o borrar asientos contables existentes")
    void triggerInmutabilidad_impideUpdateEnAsientos() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Long c1 = crearCuentaContable(token, "1.1.89.01", "Caja Trigger Test", "ACTIVO");
        Long c2 = crearCuentaContable(token, "3.89.01", "Capital Trigger Test", "PATRIMONIO_NETO");

        MvcResult asientoRes = mockMvc.perform(post("/api/contabilidad/asientos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Asiento inmutable",
                                  "lineas": [
                                    {"cuentaContableId": %d, "debe": 100.00, "haber": 0},
                                    {"cuentaContableId": %d, "debe": 0, "haber": 100.00}
                                  ]
                                }
                                """.formatted(c1, c2)))
                .andExpect(status().isCreated())
                .andReturn();
        Long asientoId = ((Number) JsonPath.read(asientoRes.getResponse().getContentAsString(), "$.id")).longValue();
        entityManager.flush();

        // El trigger de V1/V4 rechaza cualquier UPDATE sobre asientos_contables
        assertThrows(DataAccessException.class, () ->
                jdbcClient.sql("UPDATE public.asientos_contables SET descripcion = 'Alterado' WHERE id = :id")
                        .param("id", asientoId)
                        .update()
        );
    }

    @Test
    @DisplayName("CuentaContableSpecs: filtra plan de cuentas por tipo, imputable y activo vía HTTP")
    void listarCuentas_conFiltrosSpecification_filtraCorrectamente() throws Exception {
        String token = obtenerAccessTokenAdmin();
        crearCuentaContable(token, "1.9.70.01", "Activo Filtro Test", "ACTIVO");

        mockMvc.perform(get("/api/contabilidad/cuentas-contable")
                        .header("Authorization", "Bearer " + token)
                        .param("tipo", "ACTIVO")
                        .param("imputable", "true")
                        .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == '1.9.70.01')]").exists());

        mockMvc.perform(get("/api/contabilidad/cuentas-contable")
                        .header("Authorization", "Bearer " + token)
                        .param("tipo", "PASIVO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == '1.9.70.01')]").doesNotExist());
    }

    @Test
    @DisplayName("RN-CON-10: detecta desfasajes en los 4 cachés (fondo, stock, cliente, proveedor) sin autocorregir")
    void reconciliacion_conDesfasajesSimulados_detectaLosCuatroSinAutocorregir() throws Exception {
        String token = obtenerAccessTokenAdmin();

        Long ccFondoId = crearCuentaContable(token, "1.1.75.01", "Fondo Desfasaje Test", "ACTIVO");
        Long fondoId = postYExtraerId(token, "/api/contabilidad/cuentas-fondo",
                "{\"cuentaContableId\":" + ccFondoId + ",\"nombre\":\"Fondo Desfasaje\",\"tipo\":\"EFECTIVO\"}");
        Long catId = postYExtraerId(token, "/api/categorias", "{\"nombre\":\"Cat Reconc Test\"}");
        Long rubId = postYExtraerId(token, "/api/rubros", "{\"nombre\":\"Rubro Reconc Test\"}");
        Long prodId = postYExtraerId(token, "/api/productos", """
                {"sku":"SKU-REC-1","nombre":"Prod Reconc","categoriaId":%d,"rubroId":%d,
                 "unidadMedida":"UNIDAD","precioCompra":100.00,"precioVenta":200.00,"controlaStock":true,"stockMinimo":0}
                """.formatted(catId, rubId));
        Long clienteId = postYExtraerId(token, "/api/clientes",
                "{\"dni\":\"37750111\",\"nombreCompleto\":\"Cliente Reconc\"}");
        Long provId = postYExtraerId(token, "/api/proveedores",
                "{\"razonSocial\":\"Proveedor Reconc SRL\",\"telefono\":\"2214750000\"}");

        entityManager.flush();

        // Simula corrupción directa en las 4 tablas caché
        jdbcClient.sql("UPDATE public.cuentas_fondo SET saldo_actual = 100.00 WHERE id = :id").param("id", fondoId).update();
        jdbcClient.sql("UPDATE public.productos SET stock_actual = 5.000 WHERE id = :id").param("id", prodId).update();
        jdbcClient.sql("UPDATE public.clientes SET saldo = 250.00 WHERE id = :id").param("id", clienteId).update();
        jdbcClient.sql("UPDATE public.proveedores SET saldo = 300.00 WHERE id = :id").param("id", provId).update();

        mockMvc.perform(post("/api/contabilidad/reconciliacion/ejecutar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consistente").value(false))
                .andExpect(jsonPath("$.totalDiscrepancias").value(4))
                .andExpect(jsonPath("$.discrepancias[?(@.tipo == 'CUENTA_FONDO')]").exists())
                .andExpect(jsonPath("$.discrepancias[?(@.tipo == 'STOCK_PRODUCTO')]").exists())
                .andExpect(jsonPath("$.discrepancias[?(@.tipo == 'SALDO_CLIENTE')]").exists())
                .andExpect(jsonPath("$.discrepancias[?(@.tipo == 'SALDO_PROVEEDOR')]").exists());

        // Verifica que nunca autocorrija el valor en BD
        BigDecimal saldoFondo = jdbcClient.sql("SELECT saldo_actual FROM public.cuentas_fondo WHERE id = :id")
                .param("id", fondoId).query(BigDecimal.class).single();
        assertEquals(0, new BigDecimal("100.00").compareTo(saldoFondo));
    }

    @Test
    @DisplayName("CRUD-CAJ-01: editar nombre, bloquear baja con caja activa y desactivar/reactivar con saldo 0")
    void abmCuentaFondo_contraPostgresTest_validaDependenciasYSaldo() throws Exception {
        String token = obtenerAccessTokenAdmin();
        Long ccId = crearCuentaContable(token, "1.1.76.01", "Caja ABM Fondo Test", "ACTIVO");
        Long fondoId = postYExtraerId(token, "/api/contabilidad/cuentas-fondo",
                "{\"cuentaContableId\":" + ccId + ",\"nombre\":\"Fondo ABM\",\"tipo\":\"EFECTIVO\"}");

        // Edita nombre
        mockMvc.perform(put("/api/contabilidad/cuentas-fondo/{id}", fondoId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Fondo ABM Editado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Fondo ABM Editado"));

        // Vincula caja activa -> bloquea baja del fondo con 409
        Long cajaId = postYExtraerId(token, "/api/cajas",
                "{\"nombre\":\"Caja ABM Test\",\"cuentaFondoId\":" + fondoId + "}");
        mockMvc.perform(patch("/api/contabilidad/cuentas-fondo/{id}/desactivar", fondoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        // Desactiva caja -> permite desactivar y reactivar el fondo (saldo == 0)
        mockMvc.perform(patch("/api/cajas/{id}/desactivar", cajaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/contabilidad/cuentas-fondo/{id}/desactivar", fondoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/contabilidad/cuentas-fondo")
                        .header("Authorization", "Bearer " + token)
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + fondoId + ")]").doesNotExist());

        mockMvc.perform(patch("/api/contabilidad/cuentas-fondo/{id}/activar", fondoId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("REP-CON-03: genera Libro Diario, Libro Mayor y Balance de Sumas y Saldos consistentes contra PostgreSQL")
    void reportesContables_contraPostgresTest_generanDiarioMayorYSumasSaldos() throws Exception {
        String token = obtenerAccessTokenAdmin();

        Long ccCajaId = crearCuentaContable(token, "1.1.78.01", "Caja Libros Test", "ACTIVO");
        Long ccCapitalId = crearCuentaContable(token, "3.78.01", "Capital Libros Test", "PATRIMONIO_NETO");
        Long ccGastosId = crearCuentaContable(token, "5.78.01", "Gastos Libros Test", "EGRESO");

        // Asiento 1: Aporte $1000 (Debe Caja / Haber Capital)
        mockMvc.perform(post("/api/contabilidad/asientos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Aporte libros test",
                                  "lineas": [
                                    {"cuentaContableId": %d, "debe": 1000.00, "haber": 0},
                                    {"cuentaContableId": %d, "debe": 0, "haber": 1000.00}
                                  ]
                                }
                                """.formatted(ccCajaId, ccCapitalId)))
                .andExpect(status().isCreated());

        // Asiento 2: Gasto $250 (Debe Gastos / Haber Caja)
        mockMvc.perform(post("/api/contabilidad/asientos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descripcion": "Gasto libros test",
                                  "lineas": [
                                    {"cuentaContableId": %d, "debe": 250.00, "haber": 0},
                                    {"cuentaContableId": %d, "debe": 0, "haber": 250.00}
                                  ]
                                }
                                """.formatted(ccGastosId, ccCajaId)))
                .andExpect(status().isCreated());

        entityManager.flush();
        LocalDate hoy = LocalDate.now(configuracionLocalService.obtenerZonaHoraria());

        // 1. Libro Diario: aparecen ambos asientos y totalDebe == totalHaber
        MvcResult diarioRes = mockMvc.perform(get("/api/reportes/contabilidad/libro-diario")
                        .header("Authorization", "Bearer " + token)
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asientos[?(@.descripcion == 'Aporte libros test')]").exists())
                .andExpect(jsonPath("$.asientos[?(@.descripcion == 'Gasto libros test')]").exists())
                .andReturn();
        String diarioJson = diarioRes.getResponse().getContentAsString();
        BigDecimal diarioDebe = new BigDecimal(JsonPath.read(diarioJson, "$.totalDebe").toString());
        BigDecimal diarioHaber = new BigDecimal(JsonPath.read(diarioJson, "$.totalHaber").toString());
        assertEquals(0, diarioDebe.compareTo(diarioHaber));

        // 2. Libro Mayor de Caja: 2 movimientos, saldo acumulado 1000 -> 750
        mockMvc.perform(get("/api/reportes/contabilidad/libro-mayor/{id}", ccCajaId)
                        .header("Authorization", "Bearer " + token)
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoAnterior").value(0.0))
                .andExpect(jsonPath("$.totalDebe").value(1000.0))
                .andExpect(jsonPath("$.totalHaber").value(250.0))
                .andExpect(jsonPath("$.saldoFinal").value(750.0))
                .andExpect(jsonPath("$.movimientos.length()").value(2));

        // 3. Balance de Sumas y Saldos: cuadra partida doble y expone saldos exactos por cuenta
        MvcResult balanceRes = mockMvc.perform(get("/api/reportes/contabilidad/sumas-saldos")
                        .header("Authorization", "Bearer " + token)
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuentas[?(@.codigo == '1.1.78.01')].saldoDeudor").value(Matchers.contains(750.0)))
                .andExpect(jsonPath("$.cuentas[?(@.codigo == '3.78.01')].saldoAcreedor").value(Matchers.contains(1000.0)))
                .andExpect(jsonPath("$.cuentas[?(@.codigo == '5.78.01')].saldoDeudor").value(Matchers.contains(250.0)))
                .andReturn();
        String balanceJson = balanceRes.getResponse().getContentAsString();
        BigDecimal totalDeudor = new BigDecimal(JsonPath.read(balanceJson, "$.totalSaldoDeudor").toString());
        BigDecimal totalAcreedor = new BigDecimal(JsonPath.read(balanceJson, "$.totalSaldoAcreedor").toString());
        assertEquals(0, totalDeudor.compareTo(totalAcreedor));
    }

    private Long postYExtraerId(String token, String url, String json) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(res.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long crearCuentaContable(String token, String codigo, String nombre, String tipo) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/contabilidad/cuentas-contable")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "padreId": null,
                                  "codigo": "%s",
                                  "nombre": "%s",
                                  "tipo": "%s",
                                  "imputable": true
                                }
                                """.formatted(codigo, nombre, tipo)))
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