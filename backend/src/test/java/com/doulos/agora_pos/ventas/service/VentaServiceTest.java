package com.doulos.agora_pos.ventas.service;

import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.catalogo.service.PromocionService;
import com.doulos.agora_pos.catalogo.service.RubroService;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import com.doulos.agora_pos.ventas.dto.venta.*;
import com.doulos.agora_pos.ventas.entity.Venta;
import com.doulos.agora_pos.ventas.repository.DevolucionRepository;
import com.doulos.agora_pos.ventas.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock private VentaRepository ventaRepository;
    @Mock private DevolucionRepository devolucionRepository;
    @Mock private SesionCajaService sesionCajaService;
    @Mock private CajaService cajaService;
    @Mock private MedioPagoService medioPagoService;
    @Mock private ProductoService productoService;
    @Mock private RubroService rubroService;
    @Mock private PromocionService promocionService;
    @Mock private MovimientoStockService movimientoStockService;
    @Mock private ClienteService clienteService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks private VentaService service;

    private Usuario cajero;
    private Usuario supervisor;
    private Rubro rubro;
    private Producto producto;
    private CuentaContable ccCaja;
    private CuentaContable ccTesoreria;
    private CuentaFondo fondoCaja;
    private CuentaFondo fondoTesoreria;
    private Caja caja;
    private SesionCaja sesionAbierta;
    private MedioPago medioEfectivo;
    private MedioPago medioCreditoRecargo;
    private MedioPago medioFiado;

    @BeforeEach
    void setUp() {
        Permiso permisoAnular = Permiso.builder().id(1L).codigo("ventas:anular").modulo("VENTAS").build();
        Rol rolSup = Rol.builder().id(1L).nombre("SUPERVISOR").permisos(Set.of(permisoAnular)).build();

        cajero = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).roles(Set.of()).build();
        supervisor = Usuario.builder().id(2L).nombreCompleto("Supervisor").email("sup@agora.local").activo(true).roles(Set.of(rolSup)).build();

        rubro = Rubro.builder().id(1L).nombre("Almacén").activo(true).build();
        producto = Producto.builder()
                .id(10L).nombre("Yerba 1kg").rubro(rubro).unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("1000.00")).precioVenta(new BigDecimal("1500.00"))
                .controlaStock(true).stockActual(BigDecimal.TEN).activo(true).build();

        ccCaja = CuentaContable.builder().id(1L).codigo("1.1.01").nombre("Caja 1").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        ccTesoreria = CuentaContable.builder().id(2L).codigo("1.1.02").nombre("Tesorería").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();

        fondoCaja = CuentaFondo.builder().id(10L).nombre("Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(ccCaja).saldoActual(new BigDecimal("5000.00")).activo(true).build();
        fondoTesoreria = CuentaFondo.builder().id(20L).nombre("Tesorería").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(ccTesoreria).saldoActual(new BigDecimal("5000.00")).activo(true).build();

        caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();
        sesionAbierta = SesionCaja.builder().id(5L).caja(caja).usuarioApertura(cajero).montoInicial(BigDecimal.ZERO).estado(EstadoCaja.ABIERTA).build();

        medioEfectivo = MedioPago.crearEfectivoCaja("Efectivo", BigDecimal.ZERO, BigDecimal.ZERO);
        ReflectionTestUtils.setField(medioEfectivo, "id", 1L);

        medioCreditoRecargo = MedioPago.crearFondoDirecto("Crédito", FormaPago.CREDITO, fondoTesoreria, new BigDecimal("10.00"), BigDecimal.ZERO);
        ReflectionTestUtils.setField(medioCreditoRecargo, "id", 2L);

        medioFiado = MedioPago.crearCuentaCorriente("Fiado", BigDecimal.ZERO, BigDecimal.ZERO);
        ReflectionTestUtils.setField(medioFiado, "id", 3L);
    }

    @Test
    @DisplayName("RN-SEG-07: idempotencyKey repetida devuelve la venta existente sin duplicar")
    void registrarVenta_idempotencia_devuelveExistente() {
        UUID key = UUID.randomUUID();
        Venta previa = Venta.iniciar(key, sesionAbierta, cajero, null);
        ReflectionTestUtils.setField(previa, "id", 77L);
        when(ventaRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(previa));

        VentaResponse res = service.registrarVenta(
                new CrearVentaRequest(key, 5L, null, List.of(), List.of()), cajero
        );

        assertEquals(77L, res.id());
        verifyNoInteractions(sesionCajaService, movimientoStockService, asientoContableService);
    }

    @Test
    @DisplayName("RN-FIA-01 y RN-VEN-07: rechaza fiado sin cliente e ítem libre incompleto con 422")
    void registrarVenta_fiadoSinClienteEItemLibreInvalido() {
        when(ventaRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(productoService.obtenerYBloquear(10L)).thenReturn(producto);
        when(promocionService.evaluarCarrito(any())).thenReturn(Map.of());
        when(medioPagoService.obtenerOperable(3L)).thenReturn(medioFiado);

        // Fiado sin clienteId -> 422
        BusinessException exFiado = assertThrows(BusinessException.class, () -> service.registrarVenta(
                new CrearVentaRequest(
                        UUID.randomUUID(), 5L, null,
                        List.of(new CrearVentaItemRequest(10L, null, null, null, BigDecimal.ONE, null)),
                        List.of(new CrearVentaPagoRequest(3L, new BigDecimal("1500.00"), false))
                ), cajero
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exFiado.getStatus());

        // Ítem libre sin rubroId -> 422
        BusinessException exLibre = assertThrows(BusinessException.class, () -> service.registrarVenta(
                new CrearVentaRequest(
                        UUID.randomUUID(), 5L, null,
                        List.of(new CrearVentaItemRequest(null, null, "Pan", null, BigDecimal.ONE, new BigDecimal("500.00"))),
                        List.of(new CrearVentaPagoRequest(1L, new BigDecimal("500.00"), false))
                ), cajero
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exLibre.getStatus());
    }

    @Test
    @DisplayName("RN-PRO-07: omitirAjuste requiere permiso elevado (403 cajero, 201 supervisor)")
    void registrarVenta_omitirAjuste_validaPermiso() {
        when(ventaRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(sesionCajaService.exigirSesionAbierta(5L)).thenReturn(sesionAbierta);
        when(productoService.obtenerYBloquear(10L)).thenReturn(producto);
        when(promocionService.evaluarCarrito(any())).thenReturn(Map.of());
        when(medioPagoService.obtenerOperable(2L)).thenReturn(medioCreditoRecargo);

        CrearVentaRequest req = new CrearVentaRequest(
                UUID.randomUUID(), 5L, null,
                List.of(new CrearVentaItemRequest(10L, null, null, null, BigDecimal.ONE, null)),
                List.of(new CrearVentaPagoRequest(2L, new BigDecimal("1500.00"), true))
        );

        // Cajero sin permiso -> AccessDeniedException
        assertThrows(AccessDeniedException.class, () -> service.registrarVenta(req, cajero));

        // Supervisor con ventas:anular -> aplica monto base sin recargo
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoTesoreria);
        when(ventaRepository.saveAndFlush(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            ReflectionTestUtils.setField(v, "id", 10L);
            return v;
        });

        VentaResponse res = service.registrarVenta(req, supervisor);
        assertEquals(new BigDecimal("0.00"), res.recargoTotal());
        assertEquals(new BigDecimal("1500.00"), res.total());
    }

    @Test
    @DisplayName("RN-VEN-03: anularVenta rechaza venta con devoluciones previas (409)")
    void anularVenta_conDevoluciones_lanzaConflict() {
        Venta venta = Venta.iniciar(UUID.randomUUID(), sesionAbierta, cajero, null);
        ReflectionTestUtils.setField(venta, "id", 30L);
        when(ventaRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(venta));
        when(devolucionRepository.existsByVentaId(30L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
                service.anularVenta(30L, new AnularVentaRequest("Error", null), supervisor)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("RN-VEN-12: anularVenta con sesión cerrada usa cuentaFondoReversaId y sustituye cuenta en contra-asiento")
    void anularVenta_sesionCerrada_usaFondoAlternativoYSustituyeCuenta() {
        SesionCaja sesionCerrada = SesionCaja.builder()
                .id(6L).caja(caja).usuarioApertura(cajero).montoInicial(BigDecimal.ZERO).estado(EstadoCaja.CERRADA).build();
        Cliente cliente = Cliente.builder().id(3L).dni("38000111").nombreCompleto("Ana").limiteCredito(new BigDecimal("5000.00")).saldo(new BigDecimal("500.00")).activo(true).build();

        Venta venta = Venta.iniciar(UUID.randomUUID(), sesionCerrada, cajero, cliente);
        ReflectionTestUtils.setField(venta, "id", 40L);
        venta.agregarItemProducto(producto, null, rubro, BigDecimal.ONE, new BigDecimal("1500.00"), null, BigDecimal.ZERO);
        venta.agregarPago(medioEfectivo, new BigDecimal("1000.00"), false);
        venta.agregarPago(medioFiado, new BigDecimal("500.00"), false);
        venta.calcularYValidarTotales();

        when(ventaRepository.findByIdForUpdate(40L)).thenReturn(Optional.of(venta));
        when(devolucionRepository.existsByVentaId(40L)).thenReturn(false);
        when(productoService.obtenerYBloquear(10L)).thenReturn(producto);
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoTesoreria);

        VentaResponse anulada = service.anularVenta(40L, new AnularVentaRequest("Anulación día siguiente", 20L), supervisor);

        assertEquals(EstadoOperacion.ANULADA, anulada.estado());
        verify(cuentaFondoService).debitar(fondoTesoreria, new BigDecimal("1000.00"));
        verify(clienteService).acreditarSaldo(3L, new BigDecimal("500.00"));
        verify(asientoContableService).revertirPorOrigen(
                eq(TipoOrigenAsiento.VENTA), eq(40L), eq(supervisor), eq("Anulación día siguiente"),
                eq(Map.of(ccCaja.getId(), ccTesoreria))
        );
    }
}