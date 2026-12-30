package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.service.ProductoExcelService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ProductoExcelService productoExcelService;

    @Operation(summary = "Buscar productos", description = "Filtra por texto, categoría, rubro y estado. Requiere `productos:ver`. Omite `precioCompra` sin `productos:gestionar` o `compras:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Listado de productos")
    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoResponse>> buscar(
            @Parameter(description = "Texto libre para filtrar por nombre o código") @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long rubroId,
            @RequestParam(defaultValue = "false") boolean soloActivos,
            Authentication authentication
    ) {
        return ResponseEntity.ok(aplicarVisibilidadCostos(
                productoService.buscar(texto, categoriaId, rubroId, soloActivos),
                authentication
        ));
    }

    @Operation(summary = "Listar productos para reposición", description = "Devuelve productos con stock igual o inferior al mínimo. Requiere `productos:ver`. Omite `precioCompra` sin `productos:gestionar` o `compras:gestionar`.")
    @ApiResponse(responseCode = "200", description = "Productos a reponer")
    @GetMapping("/reposicion")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoResponse>> listarReposicion(Authentication authentication) {
        return ResponseEntity.ok(aplicarVisibilidadCostos(productoService.listarReposicion(), authentication));
    }

    @Operation(summary = "Buscar producto por código de barras", description = "Tratar `codigo` como texto para preservar ceros iniciales. Requiere `productos:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Código encontrado"),
            @ApiResponse(responseCode = "404", description = "Código no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/codigo/{codigo}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoCodigoResponse> buscarPorCodigo(
            @Parameter(description = "Código de barras (texto, preserva ceros iniciales)", example = "07790895000123")
            @PathVariable String codigo
    ) {
        return ResponseEntity.ok(productoService.buscarPorCodigo(codigo));
    }

    @Operation(summary = "Buscar producto por PLU", description = "Requiere `productos:ver`. Omite `precioCompra` sin `productos:gestionar` o `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "PLU no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/plu/{plu}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoResponse> buscarPorPlu(@PathVariable Integer plu, Authentication authentication) {
        return ResponseEntity.ok(aplicarVisibilidadCosto(productoService.buscarPorPlu(plu), authentication));
    }

    @Operation(summary = "Obtener producto por ID", description = "Requiere `productos:ver`. Omite `precioCompra` sin `productos:gestionar` o `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoResponse> obtener(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(aplicarVisibilidadCosto(productoService.obtenerDetalle(id), authentication));
    }

    @Operation(summary = "Crear producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código o PLU duplicado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody CrearProductoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.crear(dto));
    }

    @Operation(summary = "Editar producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto de integridad o regla de negocio", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarProductoRequest dto
    ) {
        return ResponseEntity.ok(productoService.editar(id, dto));
    }

    @Operation(summary = "Actualizar precios de un producto", description = "Registra el cambio en el historial de precios. Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Precios actualizados"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/precios")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> cambiarPrecios(
            @PathVariable Long id,
            @Valid @RequestBody CambiarPreciosRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(productoService.cambiarPrecios(id, dto, usuario));
    }

    @Operation(summary = "Listar historial de precios", description = "Requiere `productos:ver`. Omite costos de compra sin `productos:gestionar` o `compras:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial de precios del producto"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}/historial-precios")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<HistorialPrecioResponse>> listarHistorial(
            @PathVariable Long id,
            Authentication authentication
    ) {
        List<HistorialPrecioResponse> historial = productoService.listarHistorialPrecios(id);
        if (puedeVerCostos(authentication)) {
            return ResponseEntity.ok(historial);
        }
        return ResponseEntity.ok(historial.stream().map(HistorialPrecioResponse::sinCosto).toList());
    }

    @Operation(summary = "Activar producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto activado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        productoService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desactivar producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto desactivado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        productoService.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar códigos de barras del producto", description = "Requiere `productos:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de códigos"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}/codigos")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoCodigoResponse>> listarCodigos(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.listarCodigos(id));
    }

    @Operation(summary = "Agregar código de barras al producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Código agregado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Código ya registrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{id}/codigos")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoCodigoResponse> agregarCodigo(
            @PathVariable Long id,
            @Valid @RequestBody ProductoCodigoRequest dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.agregarCodigo(id, dto));
    }

    @Operation(summary = "Eliminar código de barras del producto", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Código eliminado"),
            @ApiResponse(responseCode = "404", description = "Producto o código no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{id}/codigos/{codigoId}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> eliminarCodigo(@PathVariable Long id, @PathVariable Long codigoId) {
        productoService.eliminarCodigo(id, codigoId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Exportar catálogo a Excel (.xlsx)", description = "Descarga el archivo `productos.xlsx` según filtros. Requiere `productos:gestionar`.")
    @ApiResponse(
            responseCode = "200",
            description = "Archivo Excel generado",
            content = @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", schema = @Schema(type = "string", format = "binary"))
    )
    @GetMapping("/excel")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long rubroId,
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        byte[] archivo = productoExcelService.exportarExcel(categoriaId, rubroId, soloActivos);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=productos.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    @Operation(
            summary = "Importar productos desde Excel (.xlsx)",
            description = "Validación atómica: si hay errores devuelve `422` con el detalle de filas. Usar `soloValidar=true` para vista previa sin persistir. Requiere `productos:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo válido (e importado si `soloValidar=false`)"),
            @ApiResponse(responseCode = "422", description = "El archivo contiene errores de validación")
    })
    @PostMapping(value = "/excel/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ImportacionExcelResponse> importarExcel(
            @Parameter(description = "Archivo .xlsx con productos a validar/importar") @RequestPart("archivo") MultipartFile archivo,
            @Parameter(description = "Si es true, solo valida sin guardar cambios") @RequestParam(defaultValue = "false") boolean soloValidar,
            @AuthenticationPrincipal Usuario usuario
    ) {
        ImportacionExcelResponse res = productoExcelService.importarExcel(archivo, soloValidar, usuario);
        HttpStatus status = res.valido() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT;
        return ResponseEntity.status(status).body(res);
    }

    private List<ProductoResponse> aplicarVisibilidadCostos(
            List<ProductoResponse> productos,
            Authentication authentication
    ) {
        if (puedeVerCostos(authentication)) {
            return productos;
        }
        return productos.stream().map(ProductoResponse::sinCosto).toList();
    }

    private ProductoResponse aplicarVisibilidadCosto(ProductoResponse producto, Authentication authentication) {
        return puedeVerCostos(authentication) ? producto : producto.sinCosto();
    }

    private boolean puedeVerCostos(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "productos:gestionar".equals(auth) || "compras:gestionar".equals(auth));
    }
}