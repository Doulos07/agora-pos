package com.doulos.agora_pos.stock.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.stock.dto.MovimientoStockResponse;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.dto.RegistrarMermaRequest;
import com.doulos.agora_pos.stock.entity.MovimientoStock;
import com.doulos.agora_pos.stock.repository.MovimientoStockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MovimientoStockService {

    private final MovimientoStockRepository movimientoStockRepository;
    private final ProductoService productoService;
    private final ConfiguracionLocalService configuracionLocalService;
    private final AsientoContableService asientoContableService;

    @Transactional(readOnly = true)
    public List<MovimientoStockResponse> listarKardex(Long productoId) {
        productoService.obtenerDetalle(productoId);
        return movimientoStockRepository.findByProductoIdOrderByFechaDesc(productoId).stream()
                .map(MovimientoStockResponse::fromEntity)
                .toList();
    }

    @Transactional
    public MovimientoStockResponse registrarMerma(RegistrarMermaRequest dto, Usuario usuario) {
        Producto producto = obtenerProductoParaAjusteManual(dto.productoId(), dto.cantidad());
        MovimientoStock movimiento = MovimientoStock.merma(producto, usuario, dto.cantidad(), dto.motivo());
        return persistirYContabilizarManual(producto, movimiento, usuario);
    }

    @Transactional
    public MovimientoStockResponse registrarAjuste(RegistrarAjusteStockRequest dto, Usuario usuario) {
        Producto producto = obtenerProductoParaAjusteManual(dto.productoId(), dto.cantidad());
        MovimientoStock movimiento = MovimientoStock.ajuste(
                producto, usuario, dto.direccion(), dto.cantidad(), dto.motivo()
        );
        return persistirYContabilizarManual(producto, movimiento, usuario);
    }

    // Métodos internos para ventas y compras (RN-STK-08: ignoran si controlaStock = false)

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarSalidaVenta(
            Producto producto, BigDecimal cantidadUnidades, Long ventaItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraVenta(producto, usuario, cantidadUnidades, ventaItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarAnulacionVenta(
            Producto producto, BigDecimal cantidadUnidades, Long ventaItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraAnulacionVenta(producto, usuario, cantidadUnidades, ventaItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarDevolucionCliente(
            Producto producto, BigDecimal cantidadUnidades, Long devolucionItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraDevolucionCliente(producto, usuario, cantidadUnidades, devolucionItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarEntradaCompra(
            Producto producto, BigDecimal cantidadUnidades, Long compraItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraCompra(producto, usuario, cantidadUnidades, compraItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarAnulacionCompra(
            Producto producto, BigDecimal cantidadUnidades, Long compraItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraAnulacionCompra(producto, usuario, cantidadUnidades, compraItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarReservaPedido(
            Producto producto, BigDecimal cantidadUnidades, Long pedidoItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraReservaPedido(producto, usuario, cantidadUnidades, pedidoItemId)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MovimientoStock> registrarLiberacionPedido(
            Producto producto, BigDecimal cantidadUnidades, Long pedidoItemId, Usuario usuario
    ) {
        if (!producto.isControlaStock()) {
            return Optional.empty();
        }
        return Optional.of(aplicarYGuardar(producto, MovimientoStock.paraLiberacionPedido(producto, usuario, cantidadUnidades, pedidoItemId)));
    }

    private Producto obtenerProductoParaAjusteManual(Long productoId, BigDecimal cantidad) {
        Producto producto = productoService.obtenerYBloquear(productoId);
        if (!producto.isControlaStock()) {
            throw BusinessException.unprocessable("El producto '" + producto.getNombre() + "' no controla stock");
        }
        producto.getUnidadMedida().validarCantidad(cantidad);
        return producto;
    }

    private MovimientoStockResponse persistirYContabilizarManual(
            Producto producto, MovimientoStock movimiento, Usuario usuario
    ) {
        MovimientoStock guardado = aplicarYGuardar(producto, movimiento);
        // Solo emite asiento si el producto tiene precio_compra > 0 (RN-CON-04)
        if (guardado.requiereAsientoPropio()) {
            asientoContableService.registrarDesdeOrigen(guardado, usuario);
        }
        return MovimientoStockResponse.fromEntity(guardado);
    }

    private MovimientoStock aplicarYGuardar(Producto producto, MovimientoStock movimiento) {
        boolean permiteNegativo = configuracionLocalService.permiteStockNegativo();
        producto.actualizarStock(movimiento.calcularDelta(), permiteNegativo);
        return movimientoStockRepository.save(movimiento);
    }
}