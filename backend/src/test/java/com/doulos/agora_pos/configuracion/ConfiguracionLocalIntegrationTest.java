package com.doulos.agora_pos.configuracion;

import com.jayway.jsonpath.JsonPath;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ConfiguracionLocalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET y PUT /api/configuracion: lee seed inicial, actualiza contra PostgreSQL y rechaza zona inválida")
    void cicloCompletoConfiguracion_contraPostgresTest() throws Exception {
        String token = obtenerAccessTokenAdmin();

        mockMvc.perform(get("/api/configuracion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/configuracion")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreFantasia": "Ágora Test Local",
                                  "razonSocial": "Ágora Test SRL",
                                  "cuit": "30715555558",
                                  "direccion": "Calle 50 789",
                                  "telefono": "2214112233",
                                  "zonaHoraria": "America/Argentina/Buenos_Aires",
                                  "limiteCreditoDefault": 25000.00,
                                  "permiteStockNegativo": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreFantasia").value("Ágora Test Local"))
                .andExpect(jsonPath("$.limiteCreditoDefault").value(25000.00))
                .andExpect(jsonPath("$.permiteStockNegativo").value(false));

        // Verifica persistencia en la misma transacción
        mockMvc.perform(get("/api/configuracion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreFantasia").value("Ágora Test Local"));

        // Zona horaria inválida -> 400
        mockMvc.perform(put("/api/configuracion")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombreFantasia": "Ágora",
                                  "zonaHoraria": "Zona/Inexistente",
                                  "limiteCreditoDefault": 1000.00,
                                  "permiteStockNegativo": true
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Seguridad: /api/configuracion sin token responde 401")
    void configuracion_sinToken_responde401() throws Exception {
        mockMvc.perform(get("/api/configuracion")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/configuracion").contentType(MediaType.APPLICATION_JSON).content("{}"))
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
}