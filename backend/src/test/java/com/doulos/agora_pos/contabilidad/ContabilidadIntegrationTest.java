package com.doulos.agora_pos.contabilidad;

import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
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