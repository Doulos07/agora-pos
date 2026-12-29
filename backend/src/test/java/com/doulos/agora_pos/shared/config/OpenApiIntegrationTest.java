package com.doulos.agora_pos.shared.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /v3/api-docs: expone esquema OpenAPI 3 con JWT, ApiErrorResponse y endpoints públicos/protegidos")
    void apiDocs_devuelveContratoCompleto() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("Ágora POS API"))
                .andExpect(jsonPath("$.tags", hasSize(27)))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.ApiErrorResponse").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security", hasSize(0)))
                .andExpect(jsonPath("$.paths['/api/auth/refresh'].post.security", hasSize(0)))
                .andExpect(jsonPath("$.paths['/api/auth/logout'].post.security", hasSize(0)))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.responses['403']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/ventas'].post.responses['401'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ApiErrorResponse"))
                .andExpect(jsonPath("$.paths['/api/ventas'].post.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/ventas'].post.responses['500']").exists())
                .andExpect(jsonPath("$.paths['/api/productos/excel'].get").exists())
                .andExpect(jsonPath("$.paths['/api/contabilidad/cuentas-contable'].get").exists());
    }

    @Test
    @DisplayName("GET /swagger-ui/index.html: responde 200 sin autenticación")
    void swaggerUi_esAccesibleSinAuth() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
