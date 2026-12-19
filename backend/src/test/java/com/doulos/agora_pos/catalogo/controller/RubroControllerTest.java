package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroResponse;
import com.doulos.agora_pos.catalogo.service.RubroService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RubroControllerTest {

    @Mock private RubroService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new RubroController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("CRUD rubros: valida borde 100 vs 101 y códigos 200/201/204")
    void crudYLimites() throws Exception {
        String nombre100 = "R".repeat(100);
        when(service.listar(false)).thenReturn(List.of(new RubroResponse(1L, "Almacén", true)));
        when(service.crear(any(RubroRequest.class))).thenReturn(new RubroResponse(1L, nombre100, true));
        when(service.editar(eq(1L), any(RubroRequest.class))).thenReturn(new RubroResponse(1L, "Edit", true));

        mockMvc.perform(get("/api/rubros")).andExpect(status().isOk());

        mockMvc.perform(post("/api/rubros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre100 + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/rubros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + "R".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.nombre").exists());

        mockMvc.perform(put("/api/rubros/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Edit\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/rubros/1/activar")).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/rubros/1/desactivar")).andExpect(status().isNoContent());
        verify(service).activar(1L);
        verify(service).desactivar(1L);
    }
}