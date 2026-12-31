package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionItemRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.DevolucionResponse;
import com.doulos.agora_pos.ventas.entity.Devolucion;
import com.doulos.agora_pos.ventas.entity.DevolucionItem;
import com.doulos.agora_pos.ventas.entity.Venta;
import com.doulos.agora_pos.ventas.entity.VentaItem;
import com.doulos.agora_pos.ventas.repository.DevolucionRepository;
import com.doulos.agora_pos.ventas.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DevolucionService {

    private final DevolucionRepository devolucionRepository;
    private final VentaRepository ventaRepository;
    private final SesionCajaService sesionCajaService;
    private final MedioPagoService medioPagoService;
    private final ProductoService productoService;
    private final MovimientoStockService movimientoStockService;
    private final CuentaFondoService cuentaFondoService;
    private final ClienteService clienteService;
    private final AsientoContableService asientoContableService;
    private final ConfiguracionLocalService configuracionLocalService;

    @Transactional(readOnly = true)
    public List<DevolucionResponse> listarPorRango(LocalDate desde, LocalDate hasta) {
        ZoneId zone = configuracionLocalService.obtenerZonaHoraria();
        LocalDate fechaHasta = (hasta != null) ? hasta : LocalDate.now(zone);
        LocalDate fechaDesde = (desde != null) ? desde : fechaHasta.minusDays(29);
        RangoFechasValidator.validar(fechaDesde, fechaHasta);
        OffsetDateTime desdeUtc = fechaDesde.atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime hastaUtc = fechaHasta.plusDays(1).atStartOfDay(zone).minusNanos(1).toOffsetDateTime();
        return devolucionRepository.findByFechaBetweenOrderByFechaDesc(desdeUtc, hastaUtc).stream()
                .map(DevolucionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DevolucionResponse> listarPorVenta(Long ventaId) {
        if (!ventaRepository.existsById(ventaId)) {
            throw new ResourceNotFoundException("Venta no encontrada con id: " + ventaId);
        }
        return devolucionRepository.findByVentaIdOrderByFechaDesc(ventaId).stream()
                .map(DevolucionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public DevolucionResponse obtenerDetalle(Long id) {
        Devolucion devolucion = devolucionRepository.findWithDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Devolución no encontrada con id: " + id));
        return DevolucionResponse.fromEntity(devolucion);
    }

    @Transactional
    public DevolucionResponse registrarDevolucion(CrearDevolucionRequest dto, Usuario usuario) {
        // RN-SEG-07: serializa reintentos concurrentes y devuelve la devolución existente
        devolucionRepository.adquirirLockIdempotencia("devolucion:" + dto.idempotencyKey());
        Optional<Devolucion> existente = devolucionRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return DevolucionResponse.fromEntity(existente.get());
        }

        // Bloquea la venta para evitar devoluciones o anulaciones simultáneas
        Venta venta = ventaRepository.findByIdForUpdate(dto.ventaId())
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + dto.ventaId()));
        SesionCaja sesionCaja = sesionCajaService.exigirSesionAbierta(dto.sesionCajaId());
        MedioPago medioPago = medioPagoService.obtenerOperable(dto.medioPagoId());

        Devolucion devolucion = new Devolucion(
                dto.idempotencyKey(), venta, sesionCaja, usuario, medioPago,
                dto.motivoCategoria(), dto.motivo()
        );

        Map<Long, VentaItem> itemsVentaPorId = venta.getItems().stream()
                .collect(Collectors.toMap(VentaItem::getId, Function.identity()));

        // Bloquea los productos que reingresan a stock en orden ascendente de ID
        Set<Long> productosABloquear = new TreeSet<>();
        for (CrearDevolucionItemRequest itemDto : dto.items()) {
            VentaItem ventaItem = itemsVentaPorId.get(itemDto.ventaItemId());
            if (ventaItem == null) {
                throw BusinessException.unprocessable(
                        "El ítem de venta #" + itemDto.ventaItemId() + " no pertenece a la venta #" + venta.getId()
                );
            }
            if (itemDto.reingresaStock() && ventaItem.getProducto() != null && ventaItem.getProducto().isControlaStock()) {
                productosABloquear.add(ventaItem.getProducto().getId());
            }
        }
        for (Long productoId : productosABloquear) {
            productoService.obtenerYBloquear(productoId);
        }

        // Bloquea el fondo de egreso o el cliente según la modalidad de reintegro
        CuentaFondo fondoReintegro = null;
        Cliente clienteReintegro = null;
        if (medioPago.isEsCuentaCorriente()) {
            clienteReintegro = clienteService.obtenerYBloquear(venta.getCliente().getId());
        } else {
            Long destinoId = medioPago.resolverCuentaFondoId(sesionCaja).orElseThrow();
            fondoReintegro = cuentaFondoService.obtenerYBloquearActivo(destinoId);
        }

        for (CrearDevolucionItemRequest itemDto : dto.items()) {
            VentaItem ventaItem = itemsVentaPorId.get(itemDto.ventaItemId());
            BigDecimal yaDevuelto = devolucionRepository.sumarCantidadDevueltaPorVentaItem(ventaItem.getId());
            BigDecimal disponible = ventaItem.getCantidad().subtract(yaDevuelto);
            BigDecimal montoYaDevuelto = (itemDto.cantidad().compareTo(disponible) == 0)
                    ? devolucionRepository.sumarMontoDevueltoPorVentaItem(ventaItem.getId())
                    : null;
            devolucion.agregarItem(ventaItem, itemDto.cantidad(), yaDevuelto, montoYaDevuelto, itemDto.reingresaStock());
        }

        devolucion.calcularYValidarTotal();

        // Persiste y hace flush para obtener los IDs de DevolucionItem antes del kardex
        devolucion = devolucionRepository.saveAndFlush(devolucion);

        // RN-STK-02: crea movimiento de stock solo para ítems que reingresan en buen estado
        for (DevolucionItem item : devolucion.getItems()) {
            if (item.isReingresaStock() && item.getVentaItem().getProducto() != null) {
                Producto producto = item.getVentaItem().getProducto();
                movimientoStockService.registrarDevolucionCliente(
                        producto, item.getCantidadUnidades(), item.getId(), usuario
                );
            }
        }

        // RN-VEN-05: descuenta saldo del cliente o debita el fondo (RN-CAJ-09 controla efectivo)
        if (medioPago.isEsCuentaCorriente()) {
            clienteReintegro.acreditarSaldo(devolucion.getTotal());
        } else {
            cuentaFondoService.debitar(fondoReintegro, devolucion.getTotal());
        }

        asientoContableService.registrarDesdeOrigen(devolucion, usuario);

        return DevolucionResponse.fromEntity(devolucion);
    }
}