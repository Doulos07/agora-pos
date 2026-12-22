package com.doulos.agora_pos.catalogo.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.service.ProductoExcelService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;
    private final ProductoExcelService productoExcelService;

    @GetMapping
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoResponse>> buscar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long rubroId,
            @RequestParam(defaultValue = "false") boolean soloActivos
    ) {
        return ResponseEntity.ok(productoService.buscar(texto, categoriaId, rubroId, soloActivos));
    }

    @GetMapping("/reposicion")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoResponse>> listarReposicion() {
        return ResponseEntity.ok(productoService.listarReposicion());
    }

    @GetMapping("/codigo/{codigo}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoCodigoResponse> buscarPorCodigo(@PathVariable String codigo) {
        return ResponseEntity.ok(productoService.buscarPorCodigo(codigo));
    }

    @GetMapping("/plu/{plu}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoResponse> buscarPorPlu(@PathVariable Integer plu) {
        return ResponseEntity.ok(productoService.buscarPorPlu(plu));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<ProductoResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.obtenerDetalle(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody CrearProductoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> editar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarProductoRequest dto
    ) {
        return ResponseEntity.ok(productoService.editar(id, dto));
    }

    @PatchMapping("/{id}/precios")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoResponse> cambiarPrecios(
            @PathVariable Long id,
            @Valid @RequestBody CambiarPreciosRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(productoService.cambiarPrecios(id, dto, usuario));
    }

    @GetMapping("/{id}/historial-precios")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<HistorialPrecioResponse>> listarHistorial(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.listarHistorialPrecios(id));
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> activar(@PathVariable Long id) {
        productoService.activar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        productoService.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/codigos")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<ProductoCodigoResponse>> listarCodigos(@PathVariable Long id) {
        return ResponseEntity.ok(productoService.listarCodigos(id));
    }

    @PostMapping("/{id}/codigos")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ProductoCodigoResponse> agregarCodigo(
            @PathVariable Long id,
            @Valid @RequestBody ProductoCodigoRequest dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.agregarCodigo(id, dto));
    }

    @DeleteMapping("/{id}/codigos/{codigoId}")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<Void> eliminarCodigo(@PathVariable Long id, @PathVariable Long codigoId) {
        productoService.eliminarCodigo(id, codigoId);
        return ResponseEntity.noContent().build();
    }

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

    @PostMapping(value = "/excel/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<ImportacionExcelResponse> importarExcel(
            @RequestPart("archivo") MultipartFile archivo,
            @RequestParam(defaultValue = "false") boolean soloValidar,
            @AuthenticationPrincipal Usuario usuario
    ) {
        ImportacionExcelResponse res = productoExcelService.importarExcel(archivo, soloValidar, usuario);
        HttpStatus status = res.valido() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_CONTENT;
        return ResponseEntity.status(status).body(res);
    }
}