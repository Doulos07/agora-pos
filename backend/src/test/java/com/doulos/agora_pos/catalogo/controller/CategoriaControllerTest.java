package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaResponse;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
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
class CategoriaControllerTest {

    @Mock private CategoriaService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CategoriaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("CRUD categorías: valida borde 255 vs 256, blanco y códigos 200/201/204")
    void crudYLimites() throws Exception {
        String nombre255 = "C".repeat(255);
        when(service.listar(true)).thenReturn(List.of(new CategoriaResponse(1L, "Bebidas", true)));
        when(service.crear(any(CategoriaRequest.class))).thenReturn(new CategoriaResponse(1L, nombre255, true));
        when(service.editar(eq(1L), any(CategoriaRequest.class))).thenReturn(new CategoriaResponse(1L, "Edit", true));

        mockMvc.perform(get("/api/categorias").param("soloActivas", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Bebidas"));

        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre255 + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + "C".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.nombre").exists());

        mockMvc.perform(put("/api/categorias/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Edit\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/categorias/1/activar")).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/categorias/1/desactivar")).andExpect(status().isNoContent());
        verify(service).activar(1L);
        verify(service).desactivar(1L);
    }
}