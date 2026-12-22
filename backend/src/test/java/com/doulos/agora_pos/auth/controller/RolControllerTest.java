package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.rol.PermisoResponse;
import com.doulos.agora_pos.auth.dto.rol.RolRequest;
import com.doulos.agora_pos.auth.dto.rol.RolResponse;
import com.doulos.agora_pos.auth.service.RolService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RolControllerTest {

    @Mock private RolService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new RolController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/roles: devuelve el listado de roles")
    void listarRoles_devuelve200() throws Exception {
        RolResponse resp = new RolResponse(1L, "CAJERO", null, List.of());
        when(service.listarRoles()).thenReturn(List.of(resp));

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("CAJERO"));
    }

    @Test
    @DisplayName("GET /api/roles/permisos: devuelve el catálogo de permisos")
    void listarPermisos_devuelve200() throws Exception {
        PermisoResponse permiso = new PermisoResponse(1L, "ventas:crear", "VENTAS", null);
        when(service.listarPermisos()).thenReturn(List.of(permiso));

        mockMvc.perform(get("/api/roles/permisos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("ventas:crear"));
    }

    @Test
    @DisplayName("GET /api/roles/{id}: devuelve el rol cuando existe")
    void obtener_existente_devuelve200() throws Exception {
        RolResponse resp = new RolResponse(1L, "CAJERO", "Operador de caja", List.of());
        when(service.obtenerRol(1L)).thenReturn(resp);

        mockMvc.perform(get("/api/roles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("CAJERO"));
    }

    @Test
    @DisplayName("POST /api/roles: acepta nombre en límite de 100 caracteres y responde 201")
    void crear_bordeValido_devuelve201() throws Exception {
        String nombre100 = "R".repeat(100);
        RolResponse resp = new RolResponse(1L, nombre100, null, List.of(new PermisoResponse(1L, "ventas:crear", "VENTAS", null)));
        when(service.crearRol(any(RolRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre100 + "\",\"permisoIds\":[1]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/roles: rechaza nombre de 101 caracteres y permisoIds vacío con 400")
    void crear_bordeInvalido_devuelve400() throws Exception {
        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + "R".repeat(101) + "\",\"permisoIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.permisoIds").exists());
    }

    @Test
    @DisplayName("PUT /api/roles/{id}: edita un rol válido y responde 200")
    void editar_valido_devuelve200() throws Exception {
        RolResponse resp = new RolResponse(1L, "CAJERO", null, List.of(new PermisoResponse(1L, "ventas:crear", "VENTAS", null)));
        when(service.editarRol(eq(1L), any(RolRequest.class))).thenReturn(resp);

        mockMvc.perform(put("/api/roles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"CAJERO\",\"permisoIds\":[1]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("CAJERO"));
    }
}