package com.doulos.agora_pos.auditoria;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.repository.RolRepository;
import com.doulos.agora_pos.auth.service.UsuarioService;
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

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditoriaIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioService usuarioService;
    @Autowired private AuditoriaService auditoriaService;
    @Autowired private JdbcClient jdbcClient;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("V9 Auditoría: registra alta y edición de cliente con antes/después en JSONB y bloquea consulta a SUPERVISOR")
    void auditoriaClientes_yPermisosSuperadmin() throws Exception {
        String tokenAdmin = login("admin@agora.local", "password");

        // 1. Crea cliente autenticado con admin
        MvcResult creado = mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dni": "40111222",
                                  "nombreCompleto": "Cliente Auditado",
                                  "telefono": "2214001122",
                                  "limiteCredito": 20000.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long clienteId = ((Number) JsonPath.read(creado.getResponse().getContentAsString(), "$.id")).longValue();

        // 2. Edita límite de crédito del cliente
        mockMvc.perform(put("/api/clientes/{id}", clienteId)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dni": "40111222",
                                  "nombreCompleto": "Cliente Auditado",
                                  "telefono": "2214001122",
                                  "limiteCredito": 75000.00
                                }
                                """))
                .andExpect(status().isOk());

        entityManager.flush();

        // 3. SUPERADMIN consulta historial y ve ambos eventos con snapshot antes/después
        mockMvc.perform(get("/api/auditoria")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .param("entidad", "CLIENTE")
                        .param("entidadId", clienteId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].accion").value("ACTUALIZAR"))
                .andExpect(jsonPath("$.content[0].usuarioEmail").value("admin@agora.local"))
                .andExpect(jsonPath("$.content[0].datosAnteriores.limiteCredito").value(20000.0))
                .andExpect(jsonPath("$.content[0].datosNuevos.limiteCredito").value(75000.0))
                .andExpect(jsonPath("$.content[1].accion").value("CREAR"));

        // 4. SUPERVISOR recibe 403 al consultar auditoría
        Long rolSupId = rolRepository.findAllByOrderByNombreAsc().stream()
                .filter(r -> r.getNombre().equalsIgnoreCase("SUPERVISOR"))
                .map(Rol::getId).findFirst().orElseThrow();
        usuarioService.crear(new CrearUsuarioRequest("Sup Audit", "sup.audit@agora.local", "Clave1234", Set.of(rolSupId)));
        String tokenSup = login("sup.audit@agora.local", "Clave1234");

        mockMvc.perform(get("/api/auditoria")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("V9 Auditoría: trigger de PostgreSQL bloquea UPDATE sobre auditoria_eventos")
    void triggerInmutabilidad_bloqueaModificaciones() {
        auditoriaService.registrar(
                EntidadAuditada.CONFIGURACION_LOCAL, 1L, AccionAuditoria.ACTUALIZAR,
                AuditoriaService.snapshot("permiteStockNegativo", true),
                AuditoriaService.snapshot("permiteStockNegativo", false)
        );
        entityManager.flush();

        assertThrows(DataAccessException.class, () ->
                jdbcClient.sql("UPDATE public.auditoria_eventos SET accion = 'CREAR'").update()
        );
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(res.getResponse().getContentAsString(), "$.accessToken");
    }
}