package com.doulos.agora_pos.auth;

import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.repository.RolRepository;
import com.doulos.agora_pos.auth.service.UsuarioService;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.service.ClienteService;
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

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RbacIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RolRepository rolRepository;
    @Autowired private UsuarioService usuarioService;
    @Autowired private ClienteService clienteService;

    @Test
    @DisplayName("V8 RBAC: VENDEDOR accede a cobros de clientes, pero recibe 403 en alta de clientes y aportes de tesorería")
    void vendedor_matrizDePermisosV8() throws Exception {
        Long rolVendedorId = obtenerRolId("VENDEDOR");
        usuarioService.crear(new CrearUsuarioRequest("Vendedor RBAC", "vendedor.rbac@agora.local", "Clave1234", Set.of(rolVendedorId)));
        String tokenVendedor = login("vendedor.rbac@agora.local", "Clave1234");

        Long clienteId = clienteService.crear(
                new CrearClienteRequest("39990001", "Cliente RBAC", "221400", null, new BigDecimal("5000.00"))
        ).id();

        // Puede consultar cobros de clientes por clientes:cobrar
        mockMvc.perform(get("/api/cobros-cliente/cliente/{id}", clienteId)
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isOk());

        // No puede dar de alta clientes (requiere clientes:gestionar)
        mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"39990002\",\"nombreCompleto\":\"Bloqueado\"}"))
                .andExpect(status().isForbidden());

        // No puede registrar APORTE de capital en tesorería
        mockMvc.perform(post("/api/movimientos-fondo")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey": "%s",
                                  "tipo": "APORTE",
                                  "cuentaFondoDestinoId": 1,
                                  "cuentaContableContrapartidaId": 1,
                                  "monto": 100.00,
                                  "motivo": "Intento vendedor"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("V8 RBAC: SUPERVISOR accede a compras y proveedores, pero recibe 403 en reconciliación SUPERADMIN")
    void supervisor_matrizDePermisosV8() throws Exception {
        Long rolSupervisorId = obtenerRolId("SUPERVISOR");
        usuarioService.crear(new CrearUsuarioRequest("Sup RBAC", "sup.rbac@agora.local", "Clave1234", Set.of(rolSupervisorId)));
        String tokenSup = login("sup.rbac@agora.local", "Clave1234");

        mockMvc.perform(get("/api/compras").header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/proveedores").header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isOk());

        // SUPERVISOR no accede a plan de cuentas contable (evita 403 en MovimientosFondo)
        mockMvc.perform(get("/api/contabilidad/cuentas-contable").header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/contabilidad/reconciliacion/ejecutar")
                        .header("Authorization", "Bearer " + tokenSup))
                .andExpect(status().isForbidden());
    }

    private Long obtenerRolId(String nombre) {
        return rolRepository.findAllByOrderByNombreAsc().stream()
                .filter(r -> r.getNombre().equalsIgnoreCase(nombre))
                .map(Rol::getId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Rol no encontrado en seed: " + nombre));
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