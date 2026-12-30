package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoExcelService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductoControllerTest {

    @Mock private ProductoService service;
    @Mock private ProductoExcelService excelService;
    private MockMvc mockMvc;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Admin").email("admin@agora.local").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );

        mockMvc = MockMvcBuilders.standaloneSetup(new ProductoController(service, excelService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/productos: pasa filtros de búsqueda y responde 200 (oculta costo sin permiso)")
    void buscar_conFiltros_devuelve200() throws Exception {
        when(service.buscar("Agua", 1L, 2L, true))
                .thenReturn(List.of(crearRespuestaProducto(new BigDecimal("100.00"), new BigDecimal("200.00"))));

        mockMvc.perform(get("/api/productos")
                        .param("texto", "Agua")
                        .param("categoriaId", "1")
                        .param("rubroId", "2")
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].precioCompra").doesNotExist())
                .andExpect(jsonPath("$[0].precioVenta").value(200.00));

        var authSupervisor = new UsernamePasswordAuthenticationToken(
                usuario, null, List.of(new SimpleGrantedAuthority("productos:gestionar"))
        );
        mockMvc.perform(get("/api/productos")
                        .principal(authSupervisor)
                        .param("texto", "Agua")
                        .param("categoriaId", "1")
                        .param("rubroId", "2")
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precioCompra").value(100.00));
    }

    @Test
    @DisplayName("GET /api/productos/{id}: devuelve el detalle del producto")
    void obtener_existente_devuelve200() throws Exception {
        when(service.obtenerDetalle(1L)).thenReturn(crearRespuestaProducto(BigDecimal.ZERO, BigDecimal.ZERO));

        mockMvc.perform(get("/api/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SKU-1"));
    }

    @Test
    @DisplayName("POST /api/productos: acepta bordes válidos y responde 201")
    void crear_bordeValido_devuelve201() throws Exception {
        when(service.crear(any(CrearProductoRequest.class)))
                .thenReturn(crearRespuestaProducto(BigDecimal.ZERO, BigDecimal.ZERO));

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
    }

    @Test
    @DisplayName("POST /api/productos: rechaza PLU <= 0, precios negativos y SKU > 100 con 400")
    void crear_bordeInvalido_devuelve400() throws Exception {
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
    @DisplayName("PUT /api/productos/{id}: actualiza datos válidos y responde 200")
    void editar_valido_devuelve200() throws Exception {
        when(service.editar(eq(1L), any(ActualizarProductoRequest.class)))
                .thenReturn(crearRespuestaProducto(BigDecimal.ZERO, BigDecimal.ZERO));

        mockMvc.perform(put("/api/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SKU-1",
                                  "nombre": "Agua",
                                  "categoriaId": 1,
                                  "rubroId": 2,
                                  "plu": 1,
                                  "unidadMedida": "UNIDAD",
                                  "controlaStock": true,
                                  "stockMinimo": 0.000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("PATCH /api/productos/{id}/precios: inyecta @AuthenticationPrincipal y responde 200")
    void cambiarPrecios_valido_devuelve200() throws Exception {
        when(service.cambiarPrecios(eq(1L), any(CambiarPreciosRequest.class), eq(usuario)))
                .thenReturn(crearRespuestaProducto(new BigDecimal("120.00"), new BigDecimal("250.00")));

        mockMvc.perform(patch("/api/productos/1/precios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precioCompra\":120.00,\"precioVenta\":250.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precioVenta").value(250.00));
    }

    @Test
    @DisplayName("PATCH /api/productos/{id}/activar: reactiva el producto y responde 204")
    void activar_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/productos/1/activar"))
                .andExpect(status().isNoContent());

        verify(service).activar(1L);
    }

    @Test
    @DisplayName("PATCH /api/productos/{id}/desactivar: desactiva el producto y responde 204")
    void desactivar_devuelve204() throws Exception {
        mockMvc.perform(patch("/api/productos/1/desactivar"))
                .andExpect(status().isNoContent());

        verify(service).desactivar(1L);
    }

    @Test
    @DisplayName("GET /api/productos/{id}/codigos: devuelve los códigos de barras del producto")
    void listarCodigos_devuelve200() throws Exception {
        when(service.listarCodigos(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/productos/1/codigos"))
                .andExpect(status().isOk());

        verify(service).listarCodigos(1L);
    }

    @Test
    @DisplayName("POST /api/productos/{id}/codigos: rechaza bordes inválidos con 400")
    void agregarCodigo_bordeInvalido_devuelve400() throws Exception {
        mockMvc.perform(post("/api/productos/1/codigos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"   \",\"unidadesPorBulto\":0,\"precioEspecial\":0.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.codigo").exists())
                .andExpect(jsonPath("$.fieldErrors.unidadesPorBulto").exists())
                .andExpect(jsonPath("$.fieldErrors.precioEspecial").exists());
    }

    @Test
    @DisplayName("DELETE /api/productos/{id}/codigos/{codigoId}: elimina el código y responde 204")
    void eliminarCodigo_devuelve204() throws Exception {
        mockMvc.perform(delete("/api/productos/1/codigos/5"))
                .andExpect(status().isNoContent());

        verify(service).eliminarCodigo(1L, 5L);
    }

    @Test
    @DisplayName("GET /api/productos/excel: devuelve archivo .xlsx con cabecera de descarga")
    void exportarExcel_devuelve200ConXlsx() throws Exception {
        byte[] fakeXlsx = new byte[]{80, 75, 3, 4};
        when(excelService.exportarExcel(1L, 2L, true)).thenReturn(fakeXlsx);

        mockMvc.perform(get("/api/productos/excel")
                        .param("categoriaId", "1")
                        .param("rubroId", "2")
                        .param("soloActivos", "true"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=productos.xlsx"))
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(content().bytes(fakeXlsx));
    }

    @Test
    @DisplayName("POST /api/productos/excel/importar: responde 200 si es válido y 422 si hay errores")
    void importarExcel_validoEInvalido_devuelve200Y422() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "archivo", "productos.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{80, 75, 3, 4}
        );

        when(excelService.importarExcel(any(), eq(true), eq(usuario)))
                .thenReturn(new ImportacionExcelResponse(true, true, 1, 2, 1, 1, List.of()));
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(file)
                        .param("soloValidar", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.productosACrear").value(1));

        when(excelService.importarExcel(any(), eq(false), eq(usuario)))
                .thenReturn(new ImportacionExcelResponse(
                        false, false, 0, 0, 0, 0,
                        List.of(new ErrorFilaExcel(2, "sku", "SKU duplicado"))
                ));
        mockMvc.perform(multipart("/api/productos/excel/importar")
                        .file(file)
                        .param("soloValidar", "false"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores[0].columna").value("sku"));
    }

    private ProductoResponse crearRespuestaProducto(BigDecimal precioCompra, BigDecimal precioVenta) {
        return new ProductoResponse(
                1L, "SKU-1", "Agua", 1L, "Bebidas", 2L, "Almacén", 1,
                UnidadMedida.UNIDAD, precioCompra, precioVenta, true, BigDecimal.ZERO, BigDecimal.ZERO, null, true
        );
    }
}