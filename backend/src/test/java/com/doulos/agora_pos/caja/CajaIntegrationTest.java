package com.doulos.agora_pos.caja;

import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.contabilidad.service.ReconciliacionService;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CajaIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaFondoService cuentaFondoService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcClient jdbcClient;


    @Test
    @DisplayName("Ciclo HTTP completo: crear caja -> abrir -> aporte idempotente -> cerrar con faltante -> auditar -> RN-CON-10")
    void cicloCompletoCaja_contraPostgresTest_mantieneConsistenciaContable() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // Prepara cuentas contables y fondo propios del test
        Long cuentaActivoId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.99.01", "Caja Integración Test", TipoCuentaContable.ACTIVO, true
        )).id();
        Long cuentaPatrimonioId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "3.99.01", "Aportes Integración Test", TipoCuentaContable.PATRIMONIO_NETO, true
        )).id();
        Long fondoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                cuentaActivoId, "Fondo Caja Integración", TipoCuentaFondo.EFECTIVO
        )).id();

        Long cuentaDiferenciaId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "5.99.01", "Diferencias de Caja Integración", TipoCuentaContable.EGRESO, true
        )).id();
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DIFERENCIA_CAJA, cuentaDiferenciaId);

        // 1. Crea la caja física vía HTTP
        MvcResult cajaRes = mockMvc.perform(post("/api/cajas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Caja Integración 1",
                                  "ubicacion": "Línea de cajas",
                                  "cuentaFondoId": %d
                                }
                                """.formatted(fondoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Caja Integración 1"))
                .andExpect(jsonPath("$.cuentaFondoId").value(fondoId))
                .andExpect(jsonPath("$.saldoActual").value(0))
                .andReturn();
        Number cajaIdNum = JsonPath.read(cajaRes.getResponse().getContentAsString(), "$.id");
        Long cajaId = cajaIdNum.longValue();

        // 2. RN-CAJ-08: rechaza apertura con monto inicial distinto al saldo del fondo ($0)
        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cajaId": %d,
                                  "montoInicial": 100.00
                                }
                                """.formatted(cajaId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        // 3. Abre sesión con $0.00 y verifica arqueo ciego en la respuesta operativa
        MvcResult aperturaRes = mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cajaId": %d,
                                  "montoInicial": 0.00
                                }
                                """.formatted(cajaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.efectivoEsperado").doesNotExist())
                .andReturn();
        Number sesionIdNum = JsonPath.read(aperturaRes.getResponse().getContentAsString(), "$.id");
        Long sesionId = sesionIdNum.longValue();

        // 4. RN-CAJ-01: rechaza segunda apertura simultánea sobre la misma caja
        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cajaId": %d,
                                  "montoInicial": 0.00
                                }
                                """.formatted(cajaId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 5. Consulta /activa del usuario actual
        mockMvc.perform(get("/api/sesiones-caja/activa")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sesionId));

        // 6. Registra un APORTE de $1000.00 al fondo de la caja abierta y prueba idempotencia
        UUID idempotencyKey = UUID.randomUUID();
        String aporteJson = """
                {
                  "idempotencyKey": "%s",
                  "tipo": "APORTE",
                  "cuentaFondoDestinoId": %d,
                  "cuentaContableContrapartidaId": %d,
                  "monto": 1000.00,
                  "motivo": "Cambio inicial turno"
                }
                """.formatted(idempotencyKey, fondoId, cuentaPatrimonioId);

        MvcResult mov1 = mockMvc.perform(post("/api/movimientos-fondo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aporteJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sesionCajaId").value(sesionId))
                .andReturn();
        Number mov1Id = JsonPath.read(mov1.getResponse().getContentAsString(), "$.id");

        MvcResult mov2 = mockMvc.perform(post("/api/movimientos-fondo")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aporteJson))
                .andExpect(status().isCreated())
                .andReturn();
        Number mov2Id = JsonPath.read(mov2.getResponse().getContentAsString(), "$.id");
        assertEquals(mov1Id.longValue(), mov2Id.longValue());

        // 7. Cierra declarando $950.00 (faltante de $50.00); respuesta operativa oculta diferencia
        mockMvc.perform(post("/api/sesiones-caja/{id}/cerrar", sesionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"efectivoDeclarado\": 950.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.efectivoEsperado").doesNotExist())
                .andExpect(jsonPath("$.diferencia").doesNotExist());

        // 8. Auditoría admin expone esperado ($1000), declarado ($950) y diferencia (-$50)
        MvcResult adminRes = mockMvc.perform(get("/api/sesiones-caja/{id}", sesionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String adminBody = adminRes.getResponse().getContentAsString();
        assertJsonDecimal(adminBody, "$.efectivoEsperado", "1000.00");
        assertJsonDecimal(adminBody, "$.efectivoDeclarado", "950.00");
        assertJsonDecimal(adminBody, "$.diferencia", "-50.00");

        mockMvc.perform(get("/api/sesiones-caja")
                        .header("Authorization", "Bearer " + token)
                        .param("cajaId", cajaId.toString())
                        .param("estado", "CERRADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + sesionId + ")]").exists());

        // 9. El saldo cacheado del fondo coincide con el libro diario (RN-CON-10 = 0 discrepancias)
        CuentaFondo fondoActualizado = cuentaFondoRepository.findById(fondoId).orElseThrow();
        assertEquals(0, new BigDecimal("950.00").compareTo(fondoActualizado.getSaldoActual()));

        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    @Test
    @DisplayName("RN-CAJ-03: cierre con sobrante acredita fondo, emite Debe Fondo / Haber DIFERENCIA_CAJA y cuadra RN-CON-10")
    void cierreConSobrante_contraPostgresTest_generaAsientoInvertido() throws Exception {
        String token = obtenerAccessTokenAdmin();

        Long cuentaCajaId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.98.01", "Caja Sobrante Test", TipoCuentaContable.ACTIVO, true
        )).id();
        Long cuentaDifId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "5.98.01", "Diferencia Sobrante Test", TipoCuentaContable.EGRESO, true
        )).id();
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DIFERENCIA_CAJA, cuentaDifId);

        Long fondoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                cuentaCajaId, "Fondo Sobrante Test", TipoCuentaFondo.EFECTIVO
        )).id();

        MvcResult cajaRes = mockMvc.perform(post("/api/cajas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Caja Sobrante\",\"cuentaFondoId\":" + fondoId + "}"))
                .andExpect(status().isCreated()).andReturn();
        Long cajaId = ((Number) JsonPath.read(cajaRes.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult sesionRes = mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajaId\":" + cajaId + ",\"montoInicial\":0.00}"))
                .andExpect(status().isCreated()).andReturn();
        Long sesionId = ((Number) JsonPath.read(sesionRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Cierra declarando $30.00 sobre esperado $0.00 -> sobrante +$30.00
        mockMvc.perform(post("/api/sesiones-caja/{id}/cerrar", sesionId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"efectivoDeclarado\": 30.00}"))
                .andExpect(status().isOk());

        entityManager.flush();

        // Verifica las líneas reales del asiento de sobrante en PostgreSQL
        BigDecimal debeFondo = jdbcClient.sql("""
                        SELECT la.debe FROM public.lineas_asiento la
                        JOIN public.asientos_contables a ON a.id = la.asiento_id
                        WHERE a.sesion_caja_id = :sesionId AND la.cuenta_contable_id = :cuentaId
                        """)
                .param("sesionId", sesionId).param("cuentaId", cuentaCajaId)
                .query(BigDecimal.class).single();
        BigDecimal haberDif = jdbcClient.sql("""
                        SELECT la.haber FROM public.lineas_asiento la
                        JOIN public.asientos_contables a ON a.id = la.asiento_id
                        WHERE a.sesion_caja_id = :sesionId AND la.cuenta_contable_id = :cuentaId
                        """)
                .param("sesionId", sesionId).param("cuentaId", cuentaDifId)
                .query(BigDecimal.class).single();

        assertEquals(0, new BigDecimal("30.00").compareTo(debeFondo));
        assertEquals(0, new BigDecimal("30.00").compareTo(haberDif));

        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias: " + reporte.discrepancias());
    }

    @Test
    @DisplayName("Seguridad: endpoints de caja sin token responden 401")
    void endpointsCaja_sinToken_responden401() throws Exception {
        mockMvc.perform(get("/api/cajas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajaId\": 1, \"montoInicial\": 0.00}"))
                .andExpect(status().isUnauthorized());
    }

    private String obtenerAccessTokenAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@agora.local",
                                  "password": "password"
                                }
                                """))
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