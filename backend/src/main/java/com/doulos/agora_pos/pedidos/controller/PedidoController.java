package com.doulos.agora_pos.pedidos.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.pedidos.dto.CancelarPedidoRequest;
import com.doulos.agora_pos.pedidos.dto.CrearPedidoRequest;
import com.doulos.agora_pos.pedidos.dto.PedidoResponse;
import com.doulos.agora_pos.pedidos.entity.enums.EstadoPedido;
import com.doulos.agora_pos.pedidos.service.PedidoService;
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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('pedidos:gestionar')")
@Tag(name = "Pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    @Operation(
            summary = "Listar pedidos de clientes",
            description = "Filtra por estado, cliente y rango de fechas (`LocalDate` `YYYY-MM-DD`, máximo 366 días). Requiere `pedidos:gestionar`."
    )
    @ApiResponse(responseCode = "200", description = "Listado de pedidos")
    @GetMapping
    public ResponseEntity<List<PedidoResponse>> listar(
            @RequestParam(required = false) EstadoPedido estado,
            @RequestParam(required = false) Long clienteId,
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        return ResponseEntity.ok(pedidoService.listar(estado, clienteId, desde, hasta));
    }

    @Operation(summary = "Obtener pedido por ID", description = "Requiere `pedidos:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle del pedido"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.obtener(id));
    }

    @Operation(
            summary = "Crear pedido con reserva de stock",
            description = "Operación idempotente (`idempotencyKey`). Descuenta/reserva stock (`RESERVA_PEDIDO`) sin cobrar ni emitir asiento contable hasta facturar en `/api/ventas` con `pedidoId`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido creado (o reintento idempotente)"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cliente o producto no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Stock insuficiente o regla de negocio incumplida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<PedidoResponse> crear(
            @Valid @RequestBody CrearPedidoRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.crear(dto, usuario));
    }

    @Operation(summary = "Marcar pedido como LISTO", description = "Solo válido desde `PENDIENTE`. Mantiene el stock reservado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido actualizado a LISTO"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Transición de estado inválida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping("/{id}/listo")
    public ResponseEntity<PedidoResponse> marcarListo(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.marcarListo(id));
    }

    @Operation(summary = "Cancelar pedido y liberar stock reservado", description = "Registra `LIBERACION_PEDIDO` por cada producto que controla stock.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido cancelado y stock liberado"),
            @ApiResponse(responseCode = "404", description = "Pedido no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "El pedido ya fue entregado o cancelado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<PedidoResponse> cancelar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelarPedidoRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(pedidoService.cancelar(id, dto, usuario));
    }
}
