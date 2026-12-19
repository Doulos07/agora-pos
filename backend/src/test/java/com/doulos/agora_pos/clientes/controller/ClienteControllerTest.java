package com.doulos.agora_pos.clientes.controller;

import com.doulos.agora_pos.clientes.dto.cliente.ActualizarClienteRequest;
import com.doulos.agora_pos.clientes.dto.cliente.ClienteResponse;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.service.ClienteService;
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
class ClienteControllerTest {

    @Mock
    private ClienteService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClienteController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/clientes y /{id}: pasa filtros de búsqueda y mapea 404")
    void buscarYObtener_codigosHttp() throws Exception {
        ClienteResponse dto = new ClienteResponse(
                1L, "38111222", "Ana", null, null, new BigDecimal("5000.00"), BigDecimal.ZERO, new BigDecimal("5000.00"), true
        );
        when(service.buscar("Ana", true, true)).thenReturn(List.of(dto));
        when(service.obtener(99L)).thenThrow(new ResourceNotFoundException("Cliente no encontrado"));

        mockMvc.perform(get("/api/clientes")
                        .param("texto", "Ana")
                        .param("soloActivos", "true")
                        .param("soloConDeuda", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].dni").value("38111222"));

        mockMvc.perform(get("/api/clientes/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/clientes: acepta bordes exactos (dni=20, tel=50, limite null/0.00) y responde 201")
    void crear_bordesValidos_responde201() throws Exception {
        String dni20 = "1".repeat(20);
        String tel50 = "2".repeat(50);
        when(service.crear(any(CrearClienteRequest.class))).thenReturn(new ClienteResponse(
                1L, dni20, "Cliente Borde", tel50, tel50, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true
        ));

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dni": "%s",
                                  "nombreCompleto": "Cliente Borde",
                                  "telefono": "%s",
                                  "telefonoOpcional": "%s",
                                  "limiteCredito": 0.00
                                }
                                """.formatted(dni20, tel50, tel50)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/clientes: rechaza dni>20, tel>50, nombre vacío, límite negativo o 3 decimales")
    void crear_valoresLimiteInvalidos_responde400() throws Exception {
        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dni": "%s",
                                  "nombreCompleto": "   ",
                                  "telefono": "%s",
                                  "telefonoOpcional": "%s",
                                  "limiteCredito": -0.01
                                }
                                """.formatted("1".repeat(21), "2".repeat(51), "3".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.dni").exists())
                .andExpect(jsonPath("$.fieldErrors.nombreCompleto").exists())
                .andExpect(jsonPath("$.fieldErrors.telefono").exists())
                .andExpect(jsonPath("$.fieldErrors.telefonoOpcional").exists())
                .andExpect(jsonPath("$.fieldErrors.limiteCredito").exists());

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"38111222\",\"nombreCompleto\":\"Ana\",\"limiteCredito\":100.123}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.limiteCredito").exists());
    }

    @Test
    @DisplayName("PUT /api/clientes/{id}: exige limiteCredito @NotNull y actualiza cuando es válido")
    void editar_validaLimiteObligatorio() throws Exception {
        mockMvc.perform(put("/api/clientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"38111222\",\"nombreCompleto\":\"Ana\",\"limiteCredito\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.limiteCredito").exists());

        when(service.editar(eq(1L), any(ActualizarClienteRequest.class))).thenReturn(new ClienteResponse(
                1L, "38111222", "Ana Edit", null, null, new BigDecimal("3000.00"), BigDecimal.ZERO, new BigDecimal("3000.00"), true
        ));
        mockMvc.perform(put("/api/clientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"38111222\",\"nombreCompleto\":\"Ana Edit\",\"limiteCredito\":3000.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCompleto").value("Ana Edit"));
    }

    @Test
    @DisplayName("PATCH activar/desactivar: devuelve 204 y propaga 409 si mantiene saldo pendiente")
    void activarDesactivar_codigosHttp() throws Exception {
        mockMvc.perform(patch("/api/clientes/1/activar")).andExpect(status().isNoContent());
        verify(service).activar(1L);

        doThrow(BusinessException.conflict("Tiene saldo pendiente")).when(service).desactivar(1L);
        mockMvc.perform(patch("/api/clientes/1/desactivar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}