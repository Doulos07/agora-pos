package com.doulos.agora_pos.caja.controller;

import com.doulos.agora_pos.caja.dto.medioPago.ActualizarMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.MedioPagoResponse;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.MedioPagoService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MedioPagoControllerTest {

    @Mock
    private MedioPagoService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MedioPagoController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/medios-pago y /{id}: pasa soloActivos y mapea 404")
    void listarYBuscar_codigosHttp() throws Exception {

        MedioPagoResponse efectivo = new MedioPagoResponse(
                1L, "Efectivo", FormaPago.EFECTIVO, null, null, false, true, BigDecimal.ZERO, BigDecimal.ZERO, true
        );

        when(service.listar(true)).thenReturn(List.of(efectivo));
        when(service.buscar(99L)).thenThrow(new ResourceNotFoundException("No encontrado"));
        when(service.buscar(1L)).thenReturn(efectivo);

        mockMvc.perform(get("/api/medios-pago/1")).andExpect(status().isOk());

        mockMvc.perform(get("/api/medios-pago").param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Efectivo"));

        mockMvc.perform(get("/api/medios-pago/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/medios-pago: valida bordes de @DecimalMin, @DecimalMax y @Digits")
    void crear_bordesDeValidacion() throws Exception {
        MedioPagoResponse creado = new MedioPagoResponse(
                2L, "Promo 100%", FormaPago.EFECTIVO, null, null, false, true, BigDecimal.ZERO, new BigDecimal("99.99"), true
        );
        when(service.crear(any(CrearMedioPagoRequest.class))).thenReturn(creado);

        mockMvc.perform(post("/api/medios-pago")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Promo 100%",
                                  "esCuentaCorriente": false,
                                  "usaFondoCaja": true,
                                  "recargoPorcentaje": 0.00,
                                  "descuentoPorcentaje": 99.99
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(post("/api/medios-pago")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "   ",
                                  "esCuentaCorriente": false,
                                  "usaFondoCaja": true,
                                  "recargoPorcentaje": -0.01,
                                  "descuentoPorcentaje": 100.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.recargoPorcentaje").exists())
                .andExpect(jsonPath("$.fieldErrors.descuentoPorcentaje").exists());
    }

    @Test
    @DisplayName("POST /api/medios-pago: propaga 422 por combinación inválida")
    void crear_combinacionInvalida_devuelve422() throws Exception {
        when(service.crear(any())).thenThrow(BusinessException.unprocessable("Combinación inválida"));

        mockMvc.perform(post("/api/medios-pago")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mixto\",\"esCuentaCorriente\":true,\"usaFondoCaja\":true}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    @DisplayName("PUT y PATCH activar/desactivar: validan @Valid y responden 200/204")
    void editarActivarDesactivar_codigosHttp() throws Exception {
        MedioPagoResponse editado = new MedioPagoResponse(
                1L, "Crédito 3C", FormaPago.CREDITO, 10L, "Banco", false, false, new BigDecimal("15.00"), BigDecimal.ZERO, true
        );
        when(service.editar(eq(1L), any(ActualizarMedioPagoRequest.class))).thenReturn(editado);

        mockMvc.perform(put("/api/medios-pago/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Crédito 3C\",\"recargoPorcentaje\":15.00,\"descuentoPorcentaje\":0.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recargoPorcentaje").value(15.00));

        mockMvc.perform(put("/api/medios-pago/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Crédito\",\"recargoPorcentaje\":1.123,\"descuentoPorcentaje\":0.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.recargoPorcentaje").exists());

        mockMvc.perform(patch("/api/medios-pago/1/activar")).andExpect(status().isNoContent());
        verify(service).activar(1L);

        mockMvc.perform(patch("/api/medios-pago/1/desactivar")).andExpect(status().isNoContent());
        verify(service).desactivar(1L);
    }
}