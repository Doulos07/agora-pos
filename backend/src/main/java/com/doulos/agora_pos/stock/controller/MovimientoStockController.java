package com.doulos.agora_pos.stock.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import com.doulos.agora_pos.stock.dto.MovimientoStockResponse;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.dto.RegistrarMermaRequest;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@Tag(name = "Stock")
public class MovimientoStockController {

    private final MovimientoStockService movimientoStockService;

    @Operation(summary = "Listar kardex por producto", description = "Movimientos inmutables de stock del producto (sin `PUT`/`DELETE`). Requiere `productos:ver`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial de movimientos de stock"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/productos/{productoId}")
    @PreAuthorize("hasAuthority('productos:ver')")
    public ResponseEntity<List<MovimientoStockResponse>> listarKardex(@PathVariable Long productoId) {
        return ResponseEntity.ok(movimientoStockService.listarKardex(productoId));
    }

    @Operation(summary = "Registrar merma de stock", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Merma registrada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Stock insuficiente o regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/mermas")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<MovimientoStockResponse> registrarMerma(
            @Valid @RequestBody RegistrarMermaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimientoStockService.registrarMerma(dto, usuario));
    }

    @Operation(summary = "Registrar ajuste de stock", description = "Requiere `productos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ajuste registrado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/ajustes")
    @PreAuthorize("hasAuthority('productos:gestionar')")
    public ResponseEntity<MovimientoStockResponse> registrarAjuste(
            @Valid @RequestBody RegistrarAjusteStockRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimientoStockService.registrarAjuste(dto, usuario));
    }
}