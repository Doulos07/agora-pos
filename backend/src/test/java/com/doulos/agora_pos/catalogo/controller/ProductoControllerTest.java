package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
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
class ProductoControllerTest {

    @Mock private ProductoService service;
    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new ProductoController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /api/productos: acepta bordes válidos y rechaza PLU <= 0, precios negativos y SKU > 100")
    void crear_bordesDeValidacion() throws Exception {
        ProductoResponse resp = new ProductoResponse(
                1L, "SKU-1", "Agua", 1L, "Bebidas", 2L, "Almacén", 1,
                UnidadMedida.UNIDAD, BigDecimal.ZERO, BigDecimal.ZERO, true, BigDecimal.ZERO, BigDecimal.ZERO, true
        );
        when(service.crear(any(CrearProductoRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "nombre": "Agua",
                                  "categoriaId": 1,
                                  "rubroId": 2,
                                  "plu": 1,
                                  "unidadMedida": "UNIDAD",
                                  "precioCompra": 0.00,
                                  "precioVenta": 0.00,
                                  "controlaStock": true,
                                  "stockMinimo": 0.000
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "%s",
                                  "nombre": "   ",
                                  "categoriaId": null,
                                  "rubroId": null,
                                  "plu": 0,
                                  "unidadMedida": null,
                                  "precioCompra": -0.01,
                                  "precioVenta": -1.00,
                                  "controlaStock": true,
                                  "stockMinimo": -0.001
                                }
                                """.formatted("S".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sku").exists())
                .andExpect(jsonPath("$.fieldErrors.nombre").exists())
                .andExpect(jsonPath("$.fieldErrors.plu").exists())
                .andExpect(jsonPath("$.fieldErrors.precioCompra").exists())
                .andExpect(jsonPath("$.fieldErrors.precioVenta").exists())
                .andExpect(jsonPath("$.fieldErrors.stockMinimo").exists());
    }

    @Test
    @DisplayName("PATCH /{id}/precios y POST /{id}/codigos: inyecta @AuthenticationPrincipal y valida bordes")
    void cambiarPreciosYCodigos() throws Exception {
        ProductoResponse resp = new ProductoResponse(
                1L, "SKU-1", "Agua", 1L, "Bebidas", 2L, "Almacén", 1,
                UnidadMedida.UNIDAD, new BigDecimal("120.00"), new BigDecimal("250.00"), true, BigDecimal.ZERO, BigDecimal.ZERO, true
        );
        when(service.cambiarPrecios(eq(1L), any(CambiarPreciosRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(patch("/api/productos/1/precios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":120.00,\"precioVenta\":250.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precioVenta").value(250.00));

        mockMvc.perform(post("/api/productos/1/codigos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"   \",\"unidadesPorBulto\":0,\"precioEspecial\":0.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.codigo").exists())
                .andExpect(jsonPath("$.fieldErrors.unidadesPorBulto").exists())
                .andExpect(jsonPath("$.fieldErrors.precioEspecial").exists());

        mockMvc.perform(delete("/api/productos/1/codigos/5")).andExpect(status().isNoContent());
        verify(service).eliminarCodigo(1L, 5L);
    }
}