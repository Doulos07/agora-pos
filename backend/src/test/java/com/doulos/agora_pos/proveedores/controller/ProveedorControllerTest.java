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
    @DisplayName("GET /api/proveedores: pasa filtros de búsqueda y responde 200")
    void buscar_conFiltros_devuelve200() throws Exception {
        when(service.buscar("Distri", true, false)).thenReturn(List.of(crearRespuestaProveedor()));

        mockMvc.perform(get("/api/proveedores")
                        .param("texto", "Distri")
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].razonSocial").value("Distri SA"));
    }

    @Test
    @DisplayName("GET /api/proveedores/{id}: devuelve el proveedor cuando existe")
    void obtener_existente_devuelve200() throws Exception {
        when(service.obtener(1L)).thenReturn(crearRespuestaProveedor());

        mockMvc.perform(get("/api/proveedores/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.razonSocial").value("Distri SA"));
    }

    @Test
    @DisplayName("GET /api/proveedores/{id}: responde 404 cuando no existe")
    void obtener_inexistente_devuelve404() throws Exception {
        when(service.obtener(99L)).thenThrow(new ResourceNotFoundException("No encontrado"));

        mockMvc.perform(get("/api/proveedores/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/proveedores: acepta bordes válidos (cuit=20, tel=50) y responde 201")
    void crear_bordesValidos_devuelve201() throws Exception {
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
    }

    @Test
    @DisplayName("POST /api/proveedores: rechaza razonSocial vacía y longitudes excedidas con 400")
    void crear_bordesInvalidos_devuelve400() throws Exception {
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
    @DisplayName("PUT /api/proveedores/{id}: actualiza datos válidos y responde 200")
    void editar_valido_devuelve200() throws Exception {
        when(service.editar(eq(1L), any(ProveedorRequest.class))).thenReturn(new ProveedorResponse(
                1L, "Edit SA", null, null, "221500", null, BigDecimal.ZERO, true
        ));

        mockMvc.perform(put("/api/proveedores/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"razonSocial\":\"Edit SA\",\"telefono\":\"221500\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Edit SA"));
    }

    @Test
    @DisplayName("PATCH /api/proveedores/{id}/activar: reactiva el proveedor y responde 204")
    void activar_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/proveedores/1/activar"))
                .andExpect(status().isNoContent());

        verify(service).activar(1L);
    }

    @Test
    @DisplayName("PATCH /api/proveedores/{id}/desactivar: desactiva el proveedor y responde 204")
    void desactivar_valido_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/proveedores/1/desactivar"))
                .andExpect(status().isNoContent());

        verify(service).desactivar(1L);
    }

    @Test
    @DisplayName("PATCH /api/proveedores/{id}/desactivar: responde 409 si tiene saldo pendiente")
    void desactivar_conSaldoPendiente_devuelve409() throws Exception {
        doThrow(BusinessException.conflict("Saldo pendiente")).when(service).desactivar(1L);

        mockMvc.perform(patch("/api/proveedores/1/desactivar"))
                .andExpect(status().isConflict());
    }

    private ProveedorResponse crearRespuestaProveedor() {
        return new ProveedorResponse(
                1L, "Distri SA", null, "30712345678", "221400", null, BigDecimal.ZERO, true
        );
    }
}