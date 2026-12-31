package com.doulos.agora_pos.pedidos.dto;

import com.doulos.agora_pos.pedidos.entity.Pedido;
import com.doulos.agora_pos.pedidos.entity.enums.EstadoPedido;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PedidoResponse(
        Long id,
        UUID idempotencyKey,
        Long clienteId,
        String clienteNombre,
        String clienteDni,
        Long usuarioId,
        String usuarioNombre,
        EstadoPedido estado,
        String nota,
        Long ventaId,
        OffsetDateTime fechaCreacion,
        OffsetDateTime fechaEntrega,
        OffsetDateTime fechaCancelacion,
        String motivoCancelacion,
        List<PedidoItemResponse> items
) {
    public static PedidoResponse fromEntity(Pedido p) {
        return new PedidoResponse(
                p.getId(),
                p.getIdempotencyKey(),
                p.getCliente().getId(),
                p.getCliente().getNombreCompleto(),
                p.getCliente().getDni(),
                p.getUsuario().getId(),
                p.getUsuario().getNombreCompleto(),
                p.getEstado(),
                p.getNota(),
                p.getVentaId(),
                p.getFechaCreacion(),
                p.getFechaEntrega(),
                p.getFechaCancelacion(),
                p.getMotivoCancelacion(),
                p.getItems().stream().map(PedidoItemResponse::fromEntity).toList()
        );
    }
}
