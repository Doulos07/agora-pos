package com.doulos.agora_pos.clientes;

import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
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
class ClientesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ConfiguracionLocalService configuracionLocalService;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaAutomaticaService cuentaAutomaticaService;
    @Autowired private CuentaFondoService cuentaFondoService;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private CajaService cajaService;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ReconciliacionService reconciliacionService;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Ciclo HTTP: alta con default -> validaciones caja -> cobro idempotente -> RN-FIA-06 -> RN-CON-10")
    void cicloCompletoClientesYCobros_contraPostgresTest_mantieneConsistencia() throws Exception {
        String token = obtenerAccessTokenAdmin();
        BigDecimal limiteDefault = configuracionLocalService.obtenerConfiguracion().limiteCreditoDefault();

        // Prepara cuentas contables, cuenta automática DEUDORES, fondo y caja física
        Long ccCajaId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.77.01", "Caja Clientes Test", TipoCuentaContable.ACTIVO, true
        )).id();
        Long ccDeudoresId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.77.02", "Deudores Clientes Test", TipoCuentaContable.ACTIVO, true
        )).id();
        cuentaAutomaticaService.asignarCuenta(ConceptoContable.DEUDORES, ccDeudoresId);

        Long fondoCajaId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                ccCajaId, "Fondo Caja Clientes Test", TipoCuentaFondo.EFECTIVO
        )).id();
        Long cajaId = cajaService.crearCaja(new CrearCajaRequest("Caja Clientes Test", "Salón", fondoCajaId)).id();

        // 1. RN-FIA-05: crea cliente sin limiteCredito y hereda el default del local
        MvcResult altaRes = mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dni": "39777888",
                                  "nombreCompleto": "Carlos Integración",
                                  "telefono": "2215550000"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String altaBody = altaRes.getResponse().getContentAsString();
        Long clienteId = ((Number) JsonPath.read(altaBody, "$.id")).longValue();
        assertJsonDecimal(altaBody, "$.limiteCredito", limiteDefault.toPlainString());

        // 2. Rechaza DNI duplicado con 409
        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"39777888\",\"nombreCompleto\":\"Duplicado\"}"))
                .andExpect(status().isConflict());

        // 3. RN-FIA-04: rechaza cobro con TRANSFERENCIA sobre fondo de caja física (422)
        mockMvc.perform(post("/api/cobros-cliente")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "cuentaFondoId": %d,
                                  "formaPago": "TRANSFERENCIA",
                                  "monto": 500.00
                                }
                                """.formatted(UUID.randomUUID(), clienteId, fondoCajaId)))
                .andExpect(status().is(422));

        // 4. RN-CAJ-02: rechaza cobro en EFECTIVO si la caja no tiene sesión abierta (409)
        mockMvc.perform(post("/api/cobros-cliente")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "clienteId": %d,
                                  "cuentaFondoId": %d,
                                  "formaPago": "EFECTIVO",
                                  "monto": 500.00
                                }
                                """.formatted(UUID.randomUUID(), clienteId, fondoCajaId)))
                .andExpect(status().isConflict());

        // 5. Abre sesión de caja y registra cobro idempotente (saldo cliente queda en -$500 a favor)
        MvcResult sesionRes = mockMvc.perform(post("/api/sesiones-caja/abrir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajaId\": " + cajaId + ", \"montoInicial\": 0.00}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long sesionId = ((Number) JsonPath.read(sesionRes.getResponse().getContentAsString(), "$.id")).longValue();

        UUID cobroKey = UUID.randomUUID();
        String cobroJson = """
                {
                  "idempotencyKey": "%s",
                  "clienteId": %d,
                  "cuentaFondoId": %d,
                  "formaPago": "EFECTIVO",
                  "monto": 500.00,
                  "comprobantePago": "REC-INT-01",
                  "observacion": "Adelanto cuenta corriente"
                }
                """.formatted(cobroKey, clienteId, fondoCajaId);

        MvcResult cobro1 = mockMvc.perform(post("/api/cobros-cliente")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cobroJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sesionCajaId").value(sesionId))
                .andReturn();
        Long cobro1Id = ((Number) JsonPath.read(cobro1.getResponse().getContentAsString(), "$.id")).longValue();

        // RN-SEG-07: reintento devuelve el mismo ID sin duplicar impacto
        MvcResult cobro2 = mockMvc.perform(post("/api/cobros-cliente")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cobroJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long cobro2Id = ((Number) JsonPath.read(cobro2.getResponse().getContentAsString(), "$.id")).longValue();
        assertEquals(cobro1Id, cobro2Id);

        // 6. Verifica historial, saldos en BD y bloqueo de baja por saldo!= 0 (RN-FIA-06)
        mockMvc.perform(get("/api/cobros-cliente/cliente/{id}", clienteId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        Cliente clienteActualizado = clienteRepository.findById(clienteId).orElseThrow();
        assertEquals(0, new BigDecimal("-500.00").compareTo(clienteActualizado.getSaldo()));

        CuentaFondo fondoActualizado = cuentaFondoRepository.findById(fondoCajaId).orElseThrow();
        assertEquals(0, new BigDecimal("500.00").compareTo(fondoActualizado.getSaldoActual()));

        mockMvc.perform(patch("/api/clientes/{id}/desactivar", clienteId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        // 7. Reconciliación RN-CON-10 en 0 discrepancias
        entityManager.flush();
        ReporteReconciliacionResponse reporte = reconciliacionService.ejecutarAhora();
        assertTrue(reporte.consistente(), () -> "Discrepancias detectadas: " + reporte.discrepancias());
        assertEquals(0, reporte.totalDiscrepancias());
    }

    @Test
    @DisplayName("Seguridad: endpoints de clientes y cobros sin token responden 401")
    void endpointsClientes_sinToken_responden401() throws Exception {
        mockMvc.perform(get("/api/clientes")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/cobros-cliente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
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