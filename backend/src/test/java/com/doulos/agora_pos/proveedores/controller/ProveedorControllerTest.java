package com.doulos.agora_pos.proveedores.controller;

import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.dto.ProveedorResponse;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProveedorControllerTest {

    @Mock
    private ProveedorService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProveedorController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/proveedores y /{id}: pasa filtros y mapea 404")
    void buscarYObtener_codigosHttp() throws Exception {
        ProveedorResponse dto = new ProveedorResponse(
                1L, "Distri SA", null, "30712345678", "221400", null, BigDecimal.ZERO, true
        );
        when(service.buscar("Distri", true, false)).thenReturn(List.of(dto));
        when(service.obtener(99L)).thenThrow(new ResourceNotFoundException("No encontrado"));

        mockMvc.perform(get("/api/proveedores").param("texto", "Distri").param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].razonSocial").value("Distri SA"));

        mockMvc.perform(get("/api/proveedores/99")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/proveedores: valida bordes de longitud (cuit=20, tel=50) y rechaza exceso")
    void crear_bordesDeLongitud() throws Exception {
        String cuit20 = "3".repeat(20);
        String tel50 = "2".repeat(50);
        when(service.crear(any(ProveedorRequest.class))).thenReturn(new ProveedorResponse(
                1L, "Distri Borde", null, cuit20, tel50, tel50, BigDecimal.ZERO, true
        ));

        mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razonSocial": "Distri Borde",
                                  "cuit": "%s",
                                  "telefono": "%s",
                                  "telefonoOpcional": "%s"
                                }
                                """.formatted(cuit20, tel50, tel50)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razonSocial": "   ",
                                  "cuit": "%s",
                                  "telefono": "%s",
                                  "telefonoOpcional": "%s"
                                }
                                """.formatted("3".repeat(21), "2".repeat(51), "9".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.razonSocial").exists())
                .andExpect(jsonPath("$.fieldErrors.cuit").exists())
                .andExpect(jsonPath("$.fieldErrors.telefono").exists())
                .andExpect(jsonPath("$.fieldErrors.telefonoOpcional").exists());
    }

    @Test
    @DisplayName("PUT y PATCH activar/desactivar: devuelven 200, 204 y 409")
    void editarActivarDesactivar_codigosHttp() throws Exception {
        when(service.editar(eq(1L), any(ProveedorRequest.class))).thenReturn(new ProveedorResponse(
                1L, "Edit SA", null, null, "221500", null, BigDecimal.ZERO, true
        ));

        mockMvc.perform(put("/api/proveedores/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"razonSocial\":\"Edit SA\",\"telefono\":\"221500\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Edit SA"));

        mockMvc.perform(patch("/api/proveedores/1/activar")).andExpect(status().isNoContent());
        verify(service).activar(1L);

        doThrow(BusinessException.conflict("Saldo pendiente")).when(service).desactivar(1L);
        mockMvc.perform(patch("/api/proveedores/1/desactivar")).andExpect(status().isConflict());
    }
}