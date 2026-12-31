package com.doulos.agora_pos.pedidos.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.pedidos.dto.CancelarPedidoRequest;
import com.doulos.agora_pos.pedidos.dto.CrearPedidoItemRequest;
import com.doulos.agora_pos.pedidos.dto.CrearPedidoRequest;
import com.doulos.agora_pos.pedidos.dto.PedidoResponse;
import com.doulos.agora_pos.pedidos.entity.Pedido;
import com.doulos.agora_pos.pedidos.entity.PedidoItem;
import com.doulos.agora_pos.pedidos.entity.enums.EstadoPedido;
import com.doulos.agora_pos.pedidos.repository.PedidoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ClienteService clienteService;
    private final ProductoService productoService;
    private final MovimientoStockService movimientoStockService;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(
            EstadoPedido estado, Long clienteId, LocalDate desde, LocalDate hasta
    ) {
        ZoneId zone = configuracionLocalService.obtenerZonaHoraria();
        LocalDate fechaHasta = (hasta != null) ? hasta : LocalDate.now(zone);
        LocalDate fechaDesde = (desde != null) ? desde : fechaHasta.minusDays(29);
        RangoFechasValidator.validar(fechaDesde, fechaHasta);

        OffsetDateTime desdeUtc = fechaDesde.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime hastaUtc = fechaHasta.plusDays(1).atStartOfDay(zone).minusNanos(1).toOffsetDateTime();

        return pedidoRepository.buscarPorFiltros(desdeUtc, hastaUtc, estado, clienteId).stream()
                .map(PedidoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id) {
        Pedido pedido = pedidoRepository.findWithDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + id));
        return PedidoResponse.fromEntity(pedido);
    }

    @Transactional
    public PedidoResponse crear(CrearPedidoRequest dto, Usuario usuario) {
        pedidoRepository.adquirirLockIdempotencia("pedido:" + dto.idempotencyKey());
        Optional<Pedido> existente = pedidoRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return PedidoResponse.fromEntity(existente.get());
        }

        // Valida que no se repita el mismo producto en el pedido
        Set<Long> vistos = new HashSet<>();
        for (CrearPedidoItemRequest item : dto.items()) {
            if (!vistos.add(item.productoId())) {
                throw BusinessException.unprocessable(
                        "El producto con id " + item.productoId() + " está duplicado en el pedido"
                );
            }
        }

        Cliente cliente = clienteService.obtenerYBloquear(dto.clienteId());
        cliente.validarActivo();

        // Bloquea productos en orden ascendente de ID para evitar deadlocks
        List<Long> productoIdsOrdenados = dto.items().stream()
                .map(CrearPedidoItemRequest::productoId)
                .sorted()
                .toList();
        Map<Long, Producto> productos = new HashMap<>();
        for (Long prodId : productoIdsOrdenados) {
            Producto producto = productoService.obtenerYBloquear(prodId);
            if (!producto.isActivo()) {
                throw BusinessException.unprocessable("El producto '" + producto.getNombre() + "' está inactivo");
            }
            productos.put(prodId, producto);
        }

        Pedido pedido = Pedido.crear(dto.idempotencyKey(), cliente, usuario, dto.nota());
        for (CrearPedidoItemRequest itemDto : dto.items()) {
            Producto producto = productos.get(itemDto.productoId());
            producto.getUnidadMedida().validarCantidad(itemDto.cantidad());
            pedido.agregarItem(producto, itemDto.cantidad());
        }

        pedido = pedidoRepository.saveAndFlush(pedido);

        // Descuenta/reserva stock sin cobrar ni generar asiento contable aún
        for (PedidoItem item : pedido.getItems()) {
            movimientoStockService.registrarReservaPedido(
                    item.getProducto(), item.getCantidad(), item.getId(), usuario
            );
        }

        return PedidoResponse.fromEntity(pedido);
    }

    @Transactional
    public PedidoResponse marcarListo(Long id) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + id));
        pedido.marcarListo();
        return PedidoResponse.fromEntity(pedidoRepository.findWithDetalleById(id).orElse(pedido));
    }

    @Transactional
    public PedidoResponse cancelar(Long id, CancelarPedidoRequest dto, Usuario usuario) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + id));
        if (!pedido.estaActivoParaEntrega()) {
            throw BusinessException.conflict(
                    "El pedido no se puede cancelar porque su estado actual es " + pedido.getEstado()
            );
        }

        List<Long> productoIdsOrdenados = pedido.getItems().stream()
                .map(i -> i.getProducto().getId())
                .distinct()
                .sorted()
                .toList();
        Map<Long, Producto> productos = new HashMap<>();
        for (Long prodId : productoIdsOrdenados) {
            productos.put(prodId, productoService.obtenerYBloquear(prodId));
        }

        for (PedidoItem item : pedido.getItems()) {
            movimientoStockService.registrarLiberacionPedido(
                    productos.get(item.getProducto().getId()), item.getCantidad(), item.getId(), usuario
            );
        }

        pedido.cancelar(dto != null ? dto.motivo() : null);
        return PedidoResponse.fromEntity(pedidoRepository.findWithDetalleById(id).orElse(pedido));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Pedido obtenerBloqueadoParaVenta(Long pedidoId, Long clienteId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + pedidoId));
        if (!pedido.estaActivoParaEntrega()) {
            throw BusinessException.conflict(
                    "El pedido #" + pedidoId + " no está disponible para entregar (estado: " + pedido.getEstado() + ")"
            );
        }
        if (clienteId == null || !pedido.getCliente().getId().equals(clienteId)) {
            throw BusinessException.unprocessable(
                    "El cliente de la venta debe coincidir con el cliente del pedido #" + pedidoId
            );
        }
        return pedido;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void liberarStockParaVenta(Pedido pedido, Map<Long, Producto> productosBloqueados, Usuario usuario) {
        for (PedidoItem item : pedido.getItems()) {
            Producto producto = productosBloqueados.get(item.getProducto().getId());
            movimientoStockService.registrarLiberacionPedido(
                    producto, item.getCantidad(), item.getId(), usuario
            );
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void marcarEntregado(Pedido pedido, Long ventaId) {
        pedido.marcarEntregado(ventaId);
    }
}
