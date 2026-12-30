package com.doulos.agora_pos.compras.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.compras.dto.*;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.entity.CompraItem;
import com.doulos.agora_pos.compras.repository.CompraRepository;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CompraService {

    private final CompraRepository compraRepository;
    private final ProveedorService proveedorService;
    private final ProductoService productoService;
    private final MovimientoStockService movimientoStockService;
    private final AsientoContableService asientoContableService;

    @Transactional(readOnly = true)
    public List<CompraResponse> listar(Long proveedorId) {
        List<Compra> compras = (proveedorId != null)
                ? compraRepository.findByProveedorIdOrderByFechaDesc(proveedorId)
                : compraRepository.findAllByOrderByFechaDesc();
        return compras.stream().map(c -> CompraResponse.fromEntity(c, false)).toList();
    }

    @Transactional(readOnly = true)
    public CompraResponse obtenerDetalle(Long id) {
        Compra compra = compraRepository.findWithDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compra no encontrada con id: " + id));
        return CompraResponse.fromEntity(compra, true);
    }

    @Transactional
    public CompraResponse registrarCompra(CrearCompraRequest dto, Usuario usuario) {
        // RN-SEG-07: serializa reintentos concurrentes y devuelve la compra existente
        compraRepository.adquirirLockIdempotencia("compra:" + dto.idempotencyKey());
        Optional<Compra> existente = compraRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return CompraResponse.fromEntity(existente.get(), true);
        }

        Proveedor proveedor = proveedorService.obtenerYBloquear(dto.proveedorId());
        proveedor.validarActivo();
        String nroComprobante = (dto.nroComprobante() == null || dto.nroComprobante().isBlank())
                ? null : dto.nroComprobante().trim();

        // RN-COM-01: impide duplicar comprobante confirmado para el mismo proveedor
        if (nroComprobante != null && compraRepository.existsByProveedorIdAndNroComprobanteAndEstado(
                proveedor.getId(), nroComprobante, EstadoOperacion.CONFIRMADA)) {
            throw BusinessException.conflict(
                    "Ya existe una compra confirmada con el comprobante '" + nroComprobante + "' para este proveedor"
            );
        }

        // Bloquea productos en orden ascendente de ID para evitar deadlocks
        List<Long> productoIdsOrdenados = dto.items().stream()
                .map(CrearCompraItemRequest::productoId)
                .distinct()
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

        Compra compra = Compra.iniciar(dto.idempotencyKey(), proveedor, usuario, nroComprobante);
        for (CrearCompraItemRequest itemDto : dto.items()) {
            Producto producto = productos.get(itemDto.productoId());
            compra.agregarItem(producto, itemDto.cantidadBultos(), itemDto.unidadesPorBulto(), itemDto.costoUnitario());
        }
        compra.calcularYValidarTotal();

        // Persiste y hace flush para obtener los IDs de CompraItem antes del kardex
        compra = compraRepository.saveAndFlush(compra);

        for (CompraItem item : compra.getItems()) {
            movimientoStockService.registrarEntradaCompra(
                    item.getProducto(), item.getCantidadUnidades(), item.getId(), usuario
            );
            // RN-STK-03: actualiza precio_compra y guarda historial si cambió
            productoService.actualizarPrecioCompraDesdeCompra(item.getProducto(), item.getCostoUnitario(), usuario);
        }

        proveedor.registrarDeuda(compra.getTotal());
        asientoContableService.registrarDesdeOrigen(compra, usuario);

        return CompraResponse.fromEntity(compra, true);
    }

    @Transactional
    public CompraResponse anularCompra(Long compraId, AnularCompraRequest dto, Usuario usuario) {
        Compra compra = compraRepository.findByIdForUpdate(compraId)
                .orElseThrow(() -> new ResourceNotFoundException("Compra no encontrada con id: " + compraId));

        // RN-COM-04: válida estado CONFIRMADA y PENDIENTE antes de tomar locks adicionales
        compra.anular(usuario, dto.motivo());

        Proveedor proveedor = proveedorService.obtenerYBloquear(compra.getProveedor().getId());

        // Bloquea los productos en orden ascendente antes de revertir stock
        List<Long> productoIdsOrdenados = compra.getItems().stream()
                .map(i -> i.getProducto().getId())
                .distinct()
                .sorted()
                .toList();
        for (Long prodId : productoIdsOrdenados) {
            productoService.obtenerYBloquear(prodId);
        }

        // Reversa stock respetando permite_stock_negativo (no revierte precio_compra por RN-STK-03)
        for (CompraItem item : compra.getItems()) {
            movimientoStockService.registrarAnulacionCompra(
                    item.getProducto(), item.getCantidadUnidades(), item.getId(), usuario
            );
        }

        proveedor.descontarDeuda(compra.getTotal());
        asientoContableService.revertirPorOrigen(TipoOrigenAsiento.COMPRA, compra.getId(), usuario, dto.motivo());

        return CompraResponse.fromEntity(compra, true);
    }
}