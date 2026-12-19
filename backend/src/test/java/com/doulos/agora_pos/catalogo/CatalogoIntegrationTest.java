package com.doulos.agora_pos.catalogo;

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
class CatalogoIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("Ciclo HTTP: categoría/rubro -> producto -> cambio de precios con historial -> códigos pack -> promo")
    void cicloCompletoCatalogo_contraPostgresTest() throws Exception {
        String token = obtenerAccessTokenAdmin();

        // 1. Crea categoría y rubro
        Long catId = crearYExtraerId(token, "/api/categorias", "{\"nombre\":\"Bebidas CatTest\"}");
        Long rubId = crearYExtraerId(token, "/api/rubros", "{\"nombre\":\"Almacén CatTest\"}");

        // 2. Crea producto y valida búsqueda por PLU y listado de reposición (stock 0 <= stockMinimo 5)
        Long prodId = crearYExtraerId(token, "/api/productos", """
                {
                  "sku": "SKU-CAT-01",
                  "nombre": "Cerveza Lata 473ml",
                  "categoriaId": %d,
                  "rubroId": %d,
                  "plu": 9901,
                  "unidadMedida": "UNIDAD",
                  "precioCompra": 700.00,
                  "precioVenta": 1200.00,
                  "controlaStock": true,
                  "stockMinimo": 5.000
                }
                """.formatted(catId, rubId));

        mockMvc.perform(get("/api/productos/plu/9901").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(prodId));

        mockMvc.perform(get("/api/productos/reposicion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + prodId + ")]").exists());

        // 3. RN-STK-03: mismo precio no genera historial; precio nuevo sí registra 1 entrada
        mockMvc.perform(patch("/api/productos/{id}/precios", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":700.00,\"precioVenta\":1200.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/productos/{id}/precios", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":750.00,\"precioVenta\":1300.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/productos/{id}/historial-precios", prodId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].precioVentaNuevo").value(1300.00));

        // 4. Agrega código de barras pack x6 con precio especial y lo busca por código
        mockMvc.perform(post("/api/productos/{id}/codigos", prodId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"779999900001\",\"unidadesPorBulto\":6,\"precioEspecial\":7200.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioPresentacion").value(7200.00));

        mockMvc.perform(get("/api/productos/codigo/779999900001").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadesPorBulto").value(6));

        // 5. Crea promoción vigente sobre la categoría y verifica listado soloVigentes
        Long promoId = crearYExtraerId(token, "/api/promociones", """
                {
                  "nombre": "10%% Bebidas CatTest",
                  "tipo": "PORCENTAJE",
                  "porcentajeDescuento": 10.00,
                  "categoriaId": %d
                }
                """.formatted(catId));

        mockMvc.perform(get("/api/promociones").param("soloVigentes", "true").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + promoId + ")]").exists());
    }

    private Long crearYExtraerId(String token, String url, String json) throws Exception {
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
}