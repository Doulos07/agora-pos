package com.doulos.agora_pos.stock.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import com.doulos.agora_pos.stock.dto.MovimientoStockResponse;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.dto.RegistrarMermaRequest;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.TipoMovimientoStock;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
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
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MovimientoStockControllerTest {

    @Mock private MovimientoStockService service;
    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Encargado").email("enc@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new MovimientoStockController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/stock/productos/{id}: devuelve kardex")
    void listarKardex_devuelve200() throws Exception {
        MovimientoStockResponse resp = new MovimientoStockResponse(
                1L, 10L, "Yerba", 1L, "Encargado", TipoMovimientoStock.AJUSTE,
                DireccionMovimientoStock.ENTRADA, new BigDecimal("5.000"), "Inicial", null, null, null, null, OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.listarKardex(10L)).thenReturn(List.of(resp));

        mockMvc.perform(get("/api/stock/productos/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("POST /api/stock/mermas y /ajustes: valida bordes (cantidad=0.001 vs 0.000 vs 4 decimales) y responde 201/400")
    void mermasYAjustes_bordesDeValidacion() throws Exception {
        MovimientoStockResponse resp = new MovimientoStockResponse(
                2L, 10L, "Yerba", 1L, "Encargado", TipoMovimientoStock.MERMA,
                DireccionMovimientoStock.SALIDA, new BigDecimal("0.001"), "Rotura", null, null, null, null, OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(service.registrarMerma(any(RegistrarMermaRequest.class), eq(usuario))).thenReturn(resp);
        when(service.registrarAjuste(any(RegistrarAjusteStockRequest.class), eq(usuario))).thenReturn(resp);

        mockMvc.perform(post("/api/stock/mermas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":10,\"cantidad\":0.001,\"motivo\":\"Rotura\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(post("/api/stock/mermas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":null,\"cantidad\":0.000,\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.productoId").exists())
                .andExpect(jsonPath("$.fieldErrors.cantidad").exists())
                .andExpect(jsonPath("$.fieldErrors.motivo").exists());

        mockMvc.perform(post("/api/stock/ajustes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":10,\"direccion\":\"ENTRADA\",\"cantidad\":1.2345,\"motivo\":\"4 decimales\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.cantidad").exists());

        mockMvc.perform(post("/api/stock/ajustes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":10,\"direccion\":\"ENTRADA\",\"cantidad\":2.000,\"motivo\":\"Recuento\"}"))
                .andExpect(status().isCreated());
    }
}