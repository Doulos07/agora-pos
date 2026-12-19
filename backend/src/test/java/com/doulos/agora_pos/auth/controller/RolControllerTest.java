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
    @DisplayName("GET/POST/PUT /api/roles: valida borde nombre 100 vs 101 y permisoIds no vacío")
    void crudYLimites() throws Exception {
        String nombre100 = "R".repeat(100);
        RolResponse resp = new RolResponse(1L, nombre100, null, List.of(new PermisoResponse(1L, "ventas:crear", "VENTAS", null)));
        when(service.listarRoles()).thenReturn(List.of(resp));
        when(service.listarPermisos()).thenReturn(resp.permisos());
        when(service.crearRol(any(RolRequest.class))).thenReturn(resp);
        when(service.editarRol(eq(1L), any(RolRequest.class))).thenReturn(resp);

        mockMvc.perform(get("/api/roles")).andExpect(status().isOk());
        mockMvc.perform(get("/api/roles/permisos")).andExpect(status().isOk());

        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre100 + "\",\"permisoIds\":[1]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + "R".repeat(101) + "\",\"permisoIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.permisoIds").exists());

        mockMvc.perform(put("/api/roles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"CAJERO\",\"permisoIds\":[1]}"))
                .andExpect(status().isOk());
    }
}