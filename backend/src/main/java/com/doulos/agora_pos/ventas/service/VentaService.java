package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.domain.DescuentoAplicado;
import com.doulos.agora_pos.catalogo.domain.ItemEvaluacionPromocion;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.catalogo.service.PromocionService;
import com.doulos.agora_pos.catalogo.service.RubroService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.pedidos.entity.Pedido;
import com.doulos.agora_pos.pedidos.service.PedidoService;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import com.doulos.agora_pos.shared.util.RangoFechasValidator;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import com.doulos.agora_pos.ventas.dto.venta.*;
import com.doulos.agora_pos.ventas.entity.Venta;
import com.doulos.agora_pos.ventas.entity.VentaItem;
import com.doulos.agora_pos.ventas.entity.VentaPago;
import com.doulos.agora_pos.ventas.repository.DevolucionRepository;
import com.doulos.agora_pos.ventas.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class VentaService {

    private final VentaRepository ventaRepository;
    private final DevolucionRepository devolucionRepository;
    private final SesionCajaService sesionCajaService;
    private final CajaService cajaService;
    private final MedioPagoService medioPagoService;
    private final ProductoService productoService;
    private final RubroService rubroService;
    private final PromocionService promocionService;
    private final MovimientoStockService movimientoStockService;
    private final ClienteService clienteService;
    private final CuentaFondoService cuentaFondoService;
    private final AsientoContableService asientoContableService;
    private final PedidoService pedidoService;

    @Transactional(readOnly = true)
    public List<VentaResponse> listarPorSesion(Long sesionCajaId) {
        return ventaRepository.findBySesionCajaIdOrderByFechaDesc(sesionCajaId).stream()
                .map(v -> VentaResponse.fromEntity(v, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VentaResponse> listarPorRango(OffsetDateTime desde, OffsetDateTime hasta) {
        RangoFechasValidator.validar(desde, hasta);
        return ventaRepository.findByFechaBetweenOrderByFechaDesc(desde, hasta).stream()
                .map(v -> VentaResponse.fromEntity(v, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public VentaResponse obtenerDetalle(Long id) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));
        return VentaResponse.fromEntity(venta, true);
    }

    @Transactional
    public VentaResponse registrarVenta(CrearVentaRequest dto, Usuario usuario) {
        // RN-SEG-07: devuelve la venta existente ante reintentos de red
        // RN-SEG-07: serializa reintentos concurrentes de la misma idempotencyKey
        ventaRepository.adquirirLockIdempotencia("venta:" + dto.idempotencyKey());
        Optional<Venta> existente = ventaRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return VentaResponse.fromEntity(existente.get(), true);
        }

        // RN-VEN-11: toda venta requiere sesión de caja ABIERTA
        SesionCaja sesionCaja = sesionCajaService.exigirSesionAbierta(dto.sesionCajaId());

        // Si proviene de un pedido, bloquea pedido y valida cliente antes de bloquear productos
        Pedido pedido = null;
        Set<Long> pedidoProductoIds = Set.of();
        if (dto.pedidoId() != null) {
            pedido = pedidoService.obtenerBloqueadoParaVenta(dto.pedidoId(), dto.clienteId());
            pedidoProductoIds = pedido.getItems().stream()
                    .map(i -> i.getProducto().getId())
                    .collect(java.util.stream.Collectors.toSet());
        }

        // Bloquea la unión de productos (pedido + venta) en orden ascendente para evitar deadlocks
        Map<Long, Producto> productos = bloquearProductosDeItems(dto.items(), pedidoProductoIds);

        // Prepara ítems y evalúa promociones vigentes sobre el carrito
        List<ItemPreparado> preparados = prepararItems(dto.items(), productos);
        Map<Integer, DescuentoAplicado> descuentos = evaluarPromociones(preparados);

        // Resuelve medios de pago y bloquea fondos en orden ascendente
        List<PagoPreparado> pagosPreparados = prepararPagos(dto.pagos(), usuario);
        Map<Long, CuentaFondo> fondosBloqueados = bloquearFondosDePagos(pagosPreparados, sesionCaja);

        // Valida cliente si fue informado o si algún pago es cuenta corriente (RN-FIA-01)
        boolean usaCuentaCorriente = pagosPreparados.stream().anyMatch(p -> p.medioPago().isEsCuentaCorriente());
        if (usaCuentaCorriente && dto.clienteId() == null) {
            throw BusinessException.unprocessable("Una venta con cuenta corriente exige un cliente asignado");
        }
        Cliente cliente = null;
        if (dto.clienteId() != null) {
            cliente = clienteService.obtenerYBloquear(dto.clienteId());
            cliente.validarActivo();
        }

        // Construye la venta completa y valida la matemática del ticket
        Venta venta = Venta.iniciar(dto.idempotencyKey(), sesionCaja, usuario, cliente);
        cargarItemsEnVenta(venta, preparados, descuentos);
        cargarPagosEnVenta(venta, pagosPreparados);
        venta.calcularYValidarTotales();

        // Guarda y hace flush para obtener los IDs de VentaItem antes del kardex
        venta = ventaRepository.saveAndFlush(venta);

        // Libera la reserva del pedido antes de descontar la venta para evitar doble baja de stock
        if (pedido != null) {
            pedidoService.liberarStockParaVenta(pedido, productos, usuario);
            pedidoService.marcarEntregado(pedido, venta.getId());
        }

        // Impacta stock por cada ítem de producto (RN-STK-01 y RN-STK-08)
        for (VentaItem item : venta.getItems()) {
            if (item.getProducto() != null) {
                movimientoStockService.registrarSalidaVenta(
                        item.getProducto(), item.getCantidadUnidades(), item.getId(), usuario
                );
            }
        }

        // Acredita cuentas de fondo por cada pago no fiado
        for (VentaPago pago : venta.getPagos()) {
            if (!pago.getMedioPago().isEsCuentaCorriente()) {
                Long fondoId = pago.getMedioPago().resolverCuentaFondoId(sesionCaja).orElseThrow();
                cuentaFondoService.acreditar(fondosBloqueados.get(fondoId), pago.getMonto());
            }
        }

        // Carga deuda en cuenta corriente respetando el límite de crédito (RN-FIA-02)
        BigDecimal totalFiado = venta.calcularTotalCuentaCorriente();
        if (totalFiado.compareTo(BigDecimal.ZERO) > 0) {
            cliente.cargarDeuda(totalFiado);
        }

        // Registra el asiento contable de venta y CMV (RN-CON-09)
        asientoContableService.registrarDesdeOrigen(venta, usuario);

        return VentaResponse.fromEntity(venta, true);
    }

    @Transactional
    public VentaResponse anularVenta(Long ventaId, AnularVentaRequest dto, Usuario usuario) {
        Venta venta = ventaRepository.findByIdForUpdate(ventaId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + ventaId));

        // RN-VEN-03: válida estado y devoluciones antes de bloquear recursos
        if (venta.getEstado() != EstadoOperacion.CONFIRMADA) {
            throw BusinessException.conflict("La venta #" + venta.getId() + " ya se encuentra anulada");
        }
        if (devolucionRepository.existsByVentaId(ventaId)) {
            throw BusinessException.conflict("No se puede anular una venta que tiene devoluciones registradas");
        }

        // Orden global: SesionCaja (FOR SHARE) -> Producto -> CuentaFondo -> Cliente
        CuentaFondo fondoCajaOriginal = venta.getSesionCaja().getCaja().getCuentaFondo();
        Long fondoEfectivoReversaId = venta.usaFondoCaja()
                ? resolverFondoReversaEfectivo(venta, dto.cuentaFondoReversaId())
                : null;

        // Bloquea productos en orden ascendente antes de reingresar stock
        List<Long> productoIds = venta.getItems().stream()
                .map(VentaItem::getProducto)
                .filter(Objects::nonNull)
                .map(Producto::getId)
                .distinct()
                .sorted()
                .toList();
        for (Long prodId : productoIds) {
            productoService.obtenerYBloquear(prodId);
        }

        // Bloquea fondos involucrados en orden ascendente
        Set<Long> fondosIds = new TreeSet<>();
        for (VentaPago pago : venta.getPagos()) {
            if (pago.getMedioPago().isEsCuentaCorriente()) {
                continue;
            }
            Long fondoId = pago.getMedioPago().isUsaFondoCaja()
                    ? fondoEfectivoReversaId
                    : pago.getMedioPago().getCuentaFondo().getId();
            fondosIds.add(fondoId);
        }

        Map<Long, CuentaFondo> fondosBloqueados = new HashMap<>();
        for (Long fondoId : fondosIds) {
            fondosBloqueados.put(fondoId, cuentaFondoService.obtenerYBloquearActivo(fondoId));
        }

        // Transiciona CONFIRMADA -> ANULADA
        venta.anular(usuario, dto.motivo());

        // Reversa stock por cada ítem con producto que controla stock
        for (VentaItem item : venta.getItems()) {
            if (item.getProducto() != null) {
                movimientoStockService.registrarAnulacionVenta(
                        item.getProducto(), item.getCantidadUnidades(), item.getId(), usuario
                );
            }
        }

        // Debita fondos (RN-CAJ-09 valida saldo suficiente si es efectivo)
        for (VentaPago pago : venta.getPagos()) {
            if (!pago.getMedioPago().isEsCuentaCorriente()) {
                Long fondoId = pago.getMedioPago().isUsaFondoCaja()
                        ? fondoEfectivoReversaId
                        : pago.getMedioPago().getCuentaFondo().getId();
                cuentaFondoService.debitar(fondosBloqueados.get(fondoId), pago.getMonto());
            }
        }

        // Reversa cuenta corriente del cliente si corresponde
        BigDecimal totalFiado = venta.calcularTotalCuentaCorriente();
        if (totalFiado.compareTo(BigDecimal.ZERO) > 0) {
            clienteService.acreditarSaldo(venta.getCliente().getId(), totalFiado);
        }

        // Sustituye la cuenta contable en el contra-asiento si cambió el fondo (RN-CON-10)
        Map<Long, CuentaContable> sustituciones = Map.of();
        if (fondoEfectivoReversaId != null && !fondoEfectivoReversaId.equals(fondoCajaOriginal.getId())) {
            CuentaFondo fondoAlternativo = fondosBloqueados.get(fondoEfectivoReversaId);
            sustituciones = Map.of(fondoCajaOriginal.getCuentaContable().getId(), fondoAlternativo.getCuentaContable());
        }

        asientoContableService.revertirPorOrigen(
                TipoOrigenAsiento.VENTA, venta.getId(), usuario, dto.motivo(), sustituciones
        );

        return VentaResponse.fromEntity(venta, true);
    }

    @Transactional(readOnly = true)
    public SimularVentaResponse simularVenta(SimularVentaRequest dto, Usuario usuario) {
        Map<Long, Producto> productos = cargarProductosSoloLectura(dto.items());
        List<ItemPreparado> preparados = prepararItems(dto.items(), productos);
        Map<Integer, DescuentoAplicado> descuentos = evaluarPromociones(preparados);

        List<CrearVentaPagoRequest> pagosReq = (dto.pagos() != null) ? dto.pagos() : List.of();
        List<PagoPreparado> pagosPreparados = prepararPagos(pagosReq, usuario);

        Venta simulacion = Venta.paraSimulacion();
        cargarItemsEnVenta(simulacion, preparados, descuentos);
        cargarPagosEnVenta(simulacion, pagosPreparados);
        simulacion.calcularTotalesSimulacion();

        return SimularVentaResponse.fromSimulacion(simulacion);
    }

    private Long resolverFondoReversaEfectivo(Venta venta, Long cuentaFondoReversaId) {
        if (venta.getSesionCaja().getEstado() == EstadoCaja.ABIERTA) {
            return sesionCajaService.exigirSesionAbierta(venta.getSesionCaja().getId())
                    .getCaja().getCuentaFondo().getId();
        }
        // RN-VEN-12: si se indicó un fondo alternativo, exige que sea EFECTIVO y turno abierto si es caja física
        if (cuentaFondoReversaId != null) {
            CuentaFondo fondoAlt = cuentaFondoService.obtenerYBloquearActivo(cuentaFondoReversaId);
            if (fondoAlt.getTipo() != com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo.EFECTIVO) {
                throw BusinessException.unprocessable(
                        "La reversa de una venta en efectivo debe debitarse de una cuenta de fondo de tipo EFECTIVO"
                );
            }
            cajaService.buscarPorCuentaFondoId(cuentaFondoReversaId)
                    .ifPresent(sesionCajaService::exigirSesionAbiertaPorCaja);
            return cuentaFondoReversaId;
        }
        // Si no se indicó alternativo, busca una sesión ABIERTA actual en la misma caja
        return sesionCajaService.buscarSesionAbiertaPorCaja(venta.getSesionCaja().getCaja())
                .map(s -> s.getCaja().getCuentaFondo().getId())
                .orElseThrow(() -> BusinessException.conflict(
                        "La sesión original está cerrada; abra una sesión en la caja o indique cuentaFondoReversaId"
                ));
    }


    private Map<Long, Producto> bloquearProductosDeItems(
            List<CrearVentaItemRequest> items,
            Set<Long> pedidoProductoIds
    ) {
        Set<Long> ventaProductoIds = items.stream()
                .map(CrearVentaItemRequest::productoId)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        List<Long> idsOrdenados = java.util.stream.Stream.concat(
                        ventaProductoIds.stream(), pedidoProductoIds.stream()
                )
                .distinct()
                .sorted()
                .toList();

        Map<Long, Producto> mapa = new HashMap<>();
        for (Long id : idsOrdenados) {
            Producto p = productoService.obtenerYBloquear(id);
            if (ventaProductoIds.contains(id) && !p.isActivo()) {
                throw BusinessException.unprocessable("El producto '" + p.getNombre() + "' está inactivo");
            }
            mapa.put(id, p);
        }
        return mapa;
    }

    private List<ItemPreparado> prepararItems(List<CrearVentaItemRequest> items, Map<Long, Producto> productos) {
        List<ItemPreparado> lista = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            CrearVentaItemRequest dto = items.get(i);
            if (dto.productoId() != null) {
                Producto producto = productos.get(dto.productoId());
                ProductoCodigo codigo = (dto.productoCodigoId() != null)
                        ? productoService.obtenerCodigoOperable(dto.productoCodigoId(), producto.getId())
                        : null;
                // RN-VEN-08: usa el rubro del producto por defecto, editable en mostrador
                Rubro rubro = (dto.rubroId() != null)
                        ? rubroService.obtenerActivo(dto.rubroId())
                        : producto.getRubro();
                // RN-VEN-09: si tiene código de bulto/precio especial lo usa; si no, precioVenta
                BigDecimal precioUnitario = (codigo != null)
                        ? codigo.calcularPrecioPresentacion()
                        : producto.getPrecioVenta();
                lista.add(new ItemPreparado(i, producto, codigo, null, rubro, dto.cantidad(), precioUnitario));
            } else {
                // RN-VEN-07: ítem libre exige descripción, rubro y precio unitario
                if (dto.productoCodigoId() != null) {
                    throw BusinessException.unprocessable("Un ítem libre no puede incluir productoCodigoId");
                }
                if (dto.rubroId() == null || dto.precioUnitario() == null) {
                    throw BusinessException.unprocessable("Un ítem libre requiere rubroId y precioUnitario");
                }
                Rubro rubro = rubroService.obtenerActivo(dto.rubroId());
                lista.add(new ItemPreparado(i, null, null, dto.descripcion(), rubro, dto.cantidad(), dto.precioUnitario()));
            }
        }
        return lista;
    }

    private List<PagoPreparado> prepararPagos(List<CrearVentaPagoRequest> pagos, Usuario usuario) {
        List<PagoPreparado> lista = new ArrayList<>();
        for (CrearVentaPagoRequest dto : pagos) {
            MedioPago medio = medioPagoService.obtenerOperable(dto.medioPagoId());
            boolean tieneAjuste = medio.getRecargoPorcentaje().compareTo(BigDecimal.ZERO) > 0
                    || medio.getDescuentoPorcentaje().compareTo(BigDecimal.ZERO) > 0;
            // RN-PRO-07: quitar recargo/descuento sugerido requiere permiso elevado
            if (dto.omitirAjuste() && tieneAjuste && !puedeOmitirAjusteMedioPago(usuario)) {
                throw new AccessDeniedException("No tenés permisos para quitar recargos o descuentos del medio de pago");
            }
            lista.add(new PagoPreparado(medio, dto.montoBase(), dto.omitirAjuste()));
        }
        return lista;
    }

    private boolean puedeOmitirAjusteMedioPago(Usuario usuario) {
        return usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> "cajas:gestionar".equals(auth) || "ventas:anular".equals(auth));
    }

    private Map<Long, CuentaFondo> bloquearFondosDePagos(List<PagoPreparado> pagos, SesionCaja sesionCaja) {
        Set<Long> idsOrdenados = new TreeSet<>();
        for (PagoPreparado p : pagos) {
            p.medioPago().resolverCuentaFondoId(sesionCaja).ifPresent(idsOrdenados::add);
        }
        Map<Long, CuentaFondo> bloqueados = new HashMap<>();
        for (Long id : idsOrdenados) {
            bloqueados.put(id, cuentaFondoService.obtenerYBloquearActivo(id));
        }
        return bloqueados;
    }

    private record ItemPreparado(
            int indice, Producto producto, ProductoCodigo productoCodigo,
            String descripcion, Rubro rubro, BigDecimal cantidad, BigDecimal precioUnitario
    ) {}

    private record PagoPreparado(MedioPago medioPago, BigDecimal montoBase, boolean omitirAjuste) {}

    private Map<Long, Producto> cargarProductosSoloLectura(List<CrearVentaItemRequest> items) {
        List<Long> ids = items.stream()
                .map(CrearVentaItemRequest::productoId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, Producto> mapa = new HashMap<>();
        for (Long id : ids) {
            mapa.put(id, productoService.obtenerActivo(id));
        }
        return mapa;
    }

    private Map<Integer, DescuentoAplicado> evaluarPromociones(List<ItemPreparado> preparados) {
        // Excluye precios especiales (RN-VEN-09/RN-PRO-03) y normaliza bultos estándar a unidades base
        List<ItemEvaluacionPromocion> paraPromos = preparados.stream()
                .filter(p -> p.producto() != null)
                .filter(p -> p.productoCodigo() == null
                        || p.productoCodigo().getPrecioEspecial() == null
                        || p.productoCodigo().getPrecioEspecial().compareTo(BigDecimal.ZERO) <= 0)
                .map(p -> {
                    int bulto = (p.productoCodigo() != null) ? p.productoCodigo().getUnidadesPorBulto() : 1;
                    BigDecimal cantidadBase = p.cantidad().multiply(BigDecimal.valueOf(bulto));
                    return new ItemEvaluacionPromocion(p.indice(), p.producto(), p.producto().getPrecioVenta(), cantidadBase);
                })
                .toList();
        return promocionService.evaluarCarrito(paraPromos);
    }

    private void cargarItemsEnVenta(
            Venta venta, List<ItemPreparado> preparados, Map<Integer, DescuentoAplicado> descuentos
    ) {
        for (ItemPreparado item : preparados) {
            if (item.producto() != null) {
                DescuentoAplicado desc = descuentos.get(item.indice());
                venta.agregarItemProducto(
                        item.producto(),
                        item.productoCodigo(),
                        item.rubro(),
                        item.cantidad(),
                        item.precioUnitario(),
                        desc != null ? desc.promocion() : null,
                        desc != null ? desc.descuentoMonto() : BigDecimal.ZERO
                );
            } else {
                venta.agregarItemLibre(item.descripcion(), item.rubro(), item.cantidad(), item.precioUnitario());
            }
        }
    }

    private void cargarPagosEnVenta(Venta venta, List<PagoPreparado> pagosPreparados) {
        for (PagoPreparado pago : pagosPreparados) {
            venta.agregarPago(pago.medioPago(), pago.montoBase(), pago.omitirAjuste());
        }
    }
}