package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionItemRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.CrearDevolucionRequest;
import com.doulos.agora_pos.ventas.dto.devolucion.DevolucionResponse;
import com.doulos.agora_pos.ventas.entity.Devolucion;
import com.doulos.agora_pos.ventas.entity.enums.MotivoDevolucionCategoria;
import com.doulos.agora_pos.ventas.entity.Venta;
import com.doulos.agora_pos.ventas.entity.VentaItem;
import com.doulos.agora_pos.ventas.repository.DevolucionRepository;
import com.doulos.agora_pos.ventas.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DevolucionServiceTest {

    @Mock private DevolucionRepository devolucionRepository;
    @Mock private VentaRepository ventaRepository;
    @Mock private SesionCajaService sesionCajaService;
    @Mock private MedioPagoService medioPagoService;
    @Mock private ProductoService productoService;
    @Mock private MovimientoStockService movimientoStockService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private ClienteService clienteService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks private DevolucionService service;

    private Usuario usuario;
    private Producto producto;
    private Cliente cliente;
    private CuentaFondo fondoCaja;
    private SesionCaja sesionAbierta;
    private MedioPago medioEfectivo;
    private MedioPago medioFiado;
    private Venta venta;
    private VentaItem ventaItem;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).build();
        Rubro rubro = Rubro.builder().id(1L).nombre("Almacén").activo(true).build();
        producto = Producto.builder()
                .id(10L).nombre("Fernet").rubro(rubro).unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("600.00")).precioVenta(new BigDecimal("1000.00"))
                .controlaStock(true).stockActual(BigDecimal.TEN).activo(true).build();
        cliente = Cliente.builder()
                .id(3L).dni("38111222").nombreCompleto("Ana").limiteCredito(new BigDecimal("5000.00")).saldo(new BigDecimal("1800.00")).activo(true).build();

        CuentaContable ccCaja = CuentaContable.builder().id(1L).codigo("1.1.01").nombre("Caja 1").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        fondoCaja = CuentaFondo.builder().id(10L).nombre("Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(ccCaja).saldoActual(new BigDecimal("5000.00")).activo(true).build();
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();
        sesionAbierta = SesionCaja.builder().id(5L).caja(caja).usuarioApertura(usuario).montoInicial(BigDecimal.ZERO).estado(EstadoCaja.ABIERTA).build();

        medioEfectivo = MedioPago.crearEfectivoCaja("Efectivo", BigDecimal.ZERO, BigDecimal.ZERO);
        ReflectionTestUtils.setField(medioEfectivo, "id", 1L);
        medioFiado = MedioPago.crearCuentaCorriente("Fiado", BigDecimal.ZERO, BigDecimal.ZERO);
        ReflectionTestUtils.setField(medioFiado, "id", 2L);

        // Venta de 2u con $200 de descuento promo -> subtotal neto = $1800 ($900 c/u)
        venta = Venta.iniciar(UUID.randomUUID(), sesionAbierta, usuario, cliente);
        ReflectionTestUtils.setField(venta, "id", 50L);
        ventaItem = venta.agregarItemProducto(producto, null, rubro, new BigDecimal("2"), new BigDecimal("1000.00"), null, new BigDecimal("200.00"));
        ReflectionTestUtils.setField(ventaItem, "id", 100L);
        venta.agregarPago(medioFiado, new BigDecimal("1800.00"), false);
        venta.calcularYValidarTotales();
    }

    @Test
    @DisplayName("RN-VEN-04 y RN-VEN-05: devolución con reingresaStock=true acredita cliente, reingresa stock y revierte CMV")
    void registrarDevolucion_reingresaStockYAcreditaFiado() {
        UUID key = UUID.randomUUID();
        when(devolucionRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(ventaRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(venta));
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(medioPagoService.obtenerOperable(2L)).thenReturn(medioFiado);
        when(productoService.obtenerYBloquear(10L)).thenReturn(producto);
        when(clienteService.obtenerYBloquear(3L)).thenReturn(cliente);
        when(devolucionRepository.sumarCantidadDevueltaPorVentaItem(100L)).thenReturn(BigDecimal.ZERO);
        when(devolucionRepository.saveAndFlush(any(Devolucion.class))).thenAnswer(inv -> {
            Devolucion d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 1L);
            return d;
        });

        DevolucionResponse res = service.registrarDevolucion(new CrearDevolucionRequest(
                key, 50L, 5L, 2L, MotivoDevolucionCategoria.ERROR_VENTA, "Producto equivocado",
                List.of(new CrearDevolucionItemRequest(100L, BigDecimal.ONE, true))
        ), usuario);

        assertEquals(new BigDecimal("900.00"), res.total());
        assertEquals(MotivoDevolucionCategoria.ERROR_VENTA, res.motivoCategoria());
        assertEquals(new BigDecimal("900.00"), cliente.getSaldo());
        verify(movimientoStockService).registrarDevolucionCliente(eq(producto), eq(new BigDecimal("1.000")), any(), eq(usuario));

        ArgumentCaptor<Devolucion> captor = ArgumentCaptor.forClass(Devolucion.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        List<PartidaContable> partidas = captor.getValue().generarPartidas(this::cuentaDummy);
        // 4 partidas: VENTAS/DEUDORES ($900) + MERCADERIAS/CMV ($600)
        assertEquals(4, partidas.size());
    }

    @Test
    @DisplayName("RN-STK-02: reingresaStock=false no genera movimiento de stock ni revierte CMV")
    void registrarDevolucion_sinReingresoStock_debitaFondoYSinCmv() {
        UUID key = UUID.randomUUID();
        when(devolucionRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(ventaRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(venta));
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(medioPagoService.obtenerOperable(1L)).thenReturn(medioEfectivo);
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(devolucionRepository.sumarCantidadDevueltaPorVentaItem(100L)).thenReturn(BigDecimal.ONE);
        when(devolucionRepository.sumarMontoDevueltoPorVentaItem(100L)).thenReturn(new BigDecimal("900.00"));
        when(devolucionRepository.saveAndFlush(any(Devolucion.class))).thenAnswer(inv -> inv.getArgument(0));

        DevolucionResponse sinCategoria = service.registrarDevolucion(new CrearDevolucionRequest(
                key, 50L, 5L, 1L, "Envase roto",
                List.of(new CrearDevolucionItemRequest(100L, BigDecimal.ONE, false))
        ), usuario);

        assertEquals(MotivoDevolucionCategoria.OTRO, sinCategoria.motivoCategoria());
        verifyNoInteractions(movimientoStockService);
        verify(cuentaFondoService).debitar(fondoCaja, new BigDecimal("900.00"));

        ArgumentCaptor<Devolucion> captor = ArgumentCaptor.forClass(Devolucion.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        assertEquals(2, captor.getValue().generarPartidas(this::cuentaDummy).size());
    }

    @Test
    @DisplayName("RN-VEN-04: rechaza superar la cantidad disponible a devolver (422) y venta anulada (409)")
    void registrarDevolucion_excesoCantidadYVentaAnulada() {
        when(devolucionRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(ventaRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(venta));
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(medioPagoService.obtenerOperable(1L)).thenReturn(medioEfectivo);
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(devolucionRepository.sumarCantidadDevueltaPorVentaItem(100L)).thenReturn(BigDecimal.ONE);

        // Queda 1u disponible, intenta devolver 2u -> 422
        BusinessException exExceso = assertThrows(BusinessException.class, () -> service.registrarDevolucion(
                new CrearDevolucionRequest(
                        UUID.randomUUID(), 50L, 5L, 1L, "Exceso",
                        List.of(new CrearDevolucionItemRequest(100L, new BigDecimal("2"), false))
                ), usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exExceso.getStatus());

        // Venta anulada -> 409
        venta.anular(usuario, "Anulada");
        BusinessException exAnulada = assertThrows(BusinessException.class, () -> service.registrarDevolucion(
                new CrearDevolucionRequest(
                        UUID.randomUUID(), 50L, 5L, 1L, "Sobre anulada",
                        List.of(new CrearDevolucionItemRequest(100L, BigDecimal.ONE, false))
                ), usuario
        ));
        assertEquals(HttpStatus.CONFLICT, exAnulada.getStatus());
    }

    private CuentaContable cuentaDummy(ConceptoContable concepto) {
        return CuentaContable.builder()
                .id((long) concepto.ordinal() + 100)
                .codigo("9." + concepto.ordinal())
                .nombre(concepto.name())
                .tipo(TipoCuentaContable.INGRESO)
                .imputable(true).activo(true).build();
    }

    @Test
    @DisplayName("RN-SEG-07 y RN-VEN-04: idempotencia y ajuste exacto de centavos en devoluciones parciales (200 / 3)")
    void registrarDevolucion_idempotenciaYRedondeoResidual() {
        UUID keyPrevia = UUID.randomUUID();
        Devolucion previa = new Devolucion(keyPrevia, venta, sesionAbierta, usuario, medioEfectivo, "Previa");
        ReflectionTestUtils.setField(previa, "id", 77L);
        when(devolucionRepository.findByIdempotencyKey(keyPrevia)).thenReturn(Optional.of(previa));

        DevolucionResponse idemp = service.registrarDevolucion(new CrearDevolucionRequest(
                keyPrevia, 50L, 5L, 1L, "Previa", List.of(new CrearDevolucionItemRequest(100L, BigDecimal.ONE, false))
        ), usuario);
        assertEquals(77L, idemp.id());
        verifyNoInteractions(ventaRepository, asientoContableService);

        // Venta de 3u con subtotal neto $200.00 ($66.666... c/u): la última cuota absorbe el centavo ($66.66)
        Venta ventaTres = Venta.iniciar(UUID.randomUUID(), sesionAbierta, usuario, cliente);
        ReflectionTestUtils.setField(ventaTres, "id", 60L);
        VentaItem itemTres = ventaTres.agregarItemProducto(producto, null, producto.getRubro(),
                new BigDecimal("3"), new BigDecimal("100.00"), null, new BigDecimal("100.00"));
        ReflectionTestUtils.setField(itemTres, "id", 200L);
        ventaTres.agregarPago(medioEfectivo, new BigDecimal("200.00"), false);
        ventaTres.calcularYValidarTotales();

        when(devolucionRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(ventaRepository.findByIdForUpdate(60L)).thenReturn(Optional.of(ventaTres));
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(medioPagoService.obtenerOperable(1L)).thenReturn(medioEfectivo);
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(devolucionRepository.sumarCantidadDevueltaPorVentaItem(200L)).thenReturn(new BigDecimal("2"));
        when(devolucionRepository.sumarMontoDevueltoPorVentaItem(200L)).thenReturn(new BigDecimal("133.34"));
        when(devolucionRepository.saveAndFlush(any(Devolucion.class))).thenAnswer(inv -> inv.getArgument(0));

        DevolucionResponse ultimaCuota = service.registrarDevolucion(new CrearDevolucionRequest(
                UUID.randomUUID(), 60L, 5L, 1L, "Última unidad",
                List.of(new CrearDevolucionItemRequest(200L, BigDecimal.ONE, false))
        ), usuario);

        assertEquals(new BigDecimal("66.66"), ultimaCuota.total());
    }
}