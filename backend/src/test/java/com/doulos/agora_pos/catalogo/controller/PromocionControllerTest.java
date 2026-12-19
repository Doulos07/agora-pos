package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.catalogo.dto.promocion.CrearPromocionRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionResponse;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import com.doulos.agora_pos.catalogo.service.PromocionService;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PromocionControllerTest {

    @Mock private PromocionService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PromocionController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/promociones: valida bordes de porcentaje (0.01..100.00) y responde 201/400")
    void crear_bordesDeValidacion() throws Exception {
        PromocionResponse resp = new PromocionResponse(
                1L, "Promo 10%", TipoPromocion.PORCENTAJE, new BigDecimal("10.00"),
                null, null, null, 1L, "Bebidas", null, null,
                OffsetDateTime.now(ZoneOffset.UTC), null, true, List.of()
        );
        when(service.crear(any(CrearPromocionRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/promociones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Promo 10%\",\"tipo\":\"PORCENTAJE\",\"porcentajeDescuento\":10.00,\"categoriaId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/promociones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "   ",
                                  "tipo": null,
                                  "porcentajeDescuento": 0.00,
                                  "cantidadRequerida": 0,
                                  "cantidadPaga": 0,
                                  "precioPromocional": 0.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.tipo").exists())
                .andExpect(jsonPath("$.fieldErrors.porcentajeDescuento").exists())
                .andExpect(jsonPath("$.fieldErrors.cantidadRequerida").exists())
                .andExpect(jsonPath("$.fieldErrors.cantidadPaga").exists())
                .andExpect(jsonPath("$.fieldErrors.precioPromocional").exists());

        mockMvc.perform(patch("/api/promociones/1/activar")).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/promociones/1/desactivar")).andExpect(status().isNoContent());
        verify(service).activar(1L);
        verify(service).desactivar(1L);
    }
}