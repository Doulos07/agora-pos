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
import static org.mockito.ArgumentMatchers.eq;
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
    @DisplayName("GET /api/promociones/{id}: devuelve la promoción cuando existe")
    void buscar_existente_devuelve200() throws Exception {
        when(service.buscar(1L)).thenReturn(crearRespuestaPromocion());

        mockMvc.perform(get("/api/promociones/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Promo 10%"));
    }

    @Test
    @DisplayName("POST /api/promociones: acepta datos válidos y responde 201")
    void crear_valido_devuelve201() throws Exception {
        when(service.crear(any(CrearPromocionRequest.class))).thenReturn(crearRespuestaPromocion());

        mockMvc.perform(post("/api/promociones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Promo 10%\",\"tipo\":\"PORCENTAJE\",\"porcentajeDescuento\":10.00,\"categoriaId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("PUT /api/promociones/{id}: actualiza la promoción y responde 200")
    void editar_valido_devuelve200() throws Exception {
        when(service.editar(eq(1L), any(CrearPromocionRequest.class))).thenReturn(crearRespuestaPromocion());

        mockMvc.perform(put("/api/promociones/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Promo 10%\",\"tipo\":\"PORCENTAJE\",\"porcentajeDescuento\":10.00,\"categoriaId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /api/promociones: rechaza bordes inválidos con 400")
    void crear_bordesInvalidos_devuelve400() throws Exception {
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
    }

    @Test
    @DisplayName("PATCH /api/promociones/{id}/activar: reactiva la promoción y responde 204")
    void activar_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/promociones/1/activar"))
                .andExpect(status().isNoContent());

        verify(service).activar(1L);
    }

    @Test
    @DisplayName("PATCH /api/promociones/{id}/desactivar: desactiva la promoción y responde 204")
    void desactivar_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/promociones/1/desactivar"))
                .andExpect(status().isNoContent());

        verify(service).desactivar(1L);
    }

    private PromocionResponse crearRespuestaPromocion() {
        return new PromocionResponse(
                1L, "Promo 10%", TipoPromocion.PORCENTAJE, new BigDecimal("10.00"),
                null, null, null, 1L, "Bebidas", null, null,
                OffsetDateTime.now(ZoneOffset.UTC), null, true, List.of()
        );
    }
}