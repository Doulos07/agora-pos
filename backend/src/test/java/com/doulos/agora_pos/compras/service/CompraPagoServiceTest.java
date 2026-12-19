package com.doulos.agora_pos.compras.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.compras.dto.CompraPagoResponse;
import com.doulos.agora_pos.compras.dto.RegistrarCompraPagoRequest;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.entity.CompraPago;
import com.doulos.agora_pos.compras.entity.enums.EstadoPago;
import com.doulos.agora_pos.compras.repository.CompraPagoRepository;
import com.doulos.agora_pos.compras.repository.CompraRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompraPagoServiceTest {

    @Mock private CompraPagoRepository compraPagoRepository;
    @Mock private CompraRepository compraRepository;
    @Mock private ProveedorService proveedorService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private CajaService cajaService;
    @Mock private SesionCajaService sesionCajaService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks
    private CompraPagoService service;

    private Usuario usuario;
    private Proveedor proveedor;
    private Compra compra;
    private CuentaFondo fondoBanco;
    private CuentaFondo fondoCaja;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Tesorero").email("tes@agora.local").activo(true).build();
        proveedor = Proveedor.builder()
                .id(10L).razonSocial("Distri SA").telefono("221400").saldo(new BigDecimal("1000.00")).activo(true).build();

        Producto prod = Producto.builder().id(1L).nombre("Prod").unidadMedida(UnidadMedida.UNIDAD).activo(true).build();
        compra = Compra.iniciar(UUID.randomUUID(), proveedor, usuario, "FAC-1");
        ReflectionTestUtils.setField(compra, "id", 50L);
        compra.agregarItem(prod, BigDecimal.TEN, 1, new BigDecimal("100.0000"));
        compra.calcularYValidarTotal();

        CuentaContable cc = CuentaContable.builder()
                .id(1L).codigo("1.1.01").nombre("Fondo").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        fondoBanco = CuentaFondo.builder()
                .id(20L).nombre("Banco").tipo(TipoCuentaFondo.BANCO).cuentaContable(cc).saldoActual(new BigDecimal("5000.00")).activo(true).build();
        fondoCaja = CuentaFondo.builder()
                .id(21L).nombre("Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(cc).saldoActual(new BigDecimal("5000.00")).activo(true).build();
    }

    @Test
    @DisplayName("RN-SEG-07: idempotencyKey repetida devuelve el pago existente")
    void registrarPago_idempotencia_devuelveExistente() {
        UUID key = UUID.randomUUID();
        CompraPago previo = CompraPago.crear(key, compra, fondoBanco, FormaPago.TRANSFERENCIA, usuario, null, new BigDecimal("400.00"), null);
        ReflectionTestUtils.setField(previo, "id", 9L);
        when(compraPagoRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(previo));
        when(compraPagoRepository.sumarPagosPorCompra(50L)).thenReturn(new BigDecimal("400.00"));

        CompraPagoResponse res = service.registrarPago(
                50L, new RegistrarCompraPagoRequest(key, 20L, FormaPago.TRANSFERENCIA, new BigDecimal("400.00"), null), usuario
        );

        assertEquals(9L, res.id());
        assertEquals(new BigDecimal("600.00"), res.saldoPendienteCompra());
        verifyNoInteractions(cuentaFondoService, asientoContableService);
    }

    @Test
    @DisplayName("RN-COM-02: pago parcial pasa a PARCIAL, pago exacto restante pasa a PAGADO y exceso de 0.01 falla 422")
    void registrarPago_transicionesDeEstadoYTope() {
        when(compraPagoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(compraRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(compra));
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoBanco);
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        when(compraPagoRepository.save(any(CompraPago.class))).thenAnswer(inv -> inv.getArgument(0));

        // 1. Pago parcial de $400 -> PARCIAL, pendiente $600
        when(compraPagoRepository.sumarPagosPorCompra(50L)).thenReturn(BigDecimal.ZERO);
        CompraPagoResponse p1 = service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 20L, FormaPago.TRANSFERENCIA, new BigDecimal("400.00"), "TRF-1"), usuario
        );
        assertEquals(EstadoPago.PARCIAL, p1.estadoPagoCompra());
        assertEquals(new BigDecimal("600.00"), p1.saldoPendienteCompra());

        // 2. Exceso de $0.01 ($600.01 > $600.00) -> 422
        when(compraPagoRepository.sumarPagosPorCompra(50L)).thenReturn(new BigDecimal("400.00"));
        BusinessException exExceso = assertThrows(BusinessException.class, () -> service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 20L, FormaPago.TRANSFERENCIA, new BigDecimal("600.01"), null), usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exExceso.getStatus());

        // 3. Pago exacto restante ($600.00) -> PAGADO, pendiente $0.00
        CompraPagoResponse p2 = service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 20L, FormaPago.TRANSFERENCIA, new BigDecimal("600.00"), "TRF-2"), usuario
        );
        assertEquals(EstadoPago.PAGADO, p2.estadoPagoCompra());
        assertEquals(new BigDecimal("0.00"), p2.saldoPendienteCompra());
        assertEquals(0, BigDecimal.ZERO.compareTo(proveedor.getSaldo()));

        // 4. Intento de pago sobre compra ya PAGADA -> 409
        BusinessException exPagada = assertThrows(BusinessException.class, () -> service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 20L, FormaPago.TRANSFERENCIA, new BigDecimal("1.00"), null), usuario
        ));
        assertEquals(HttpStatus.CONFLICT, exPagada.getStatus());
    }

    @Test
    @DisplayName("RN-COM-05 y RN-CAJ-02: pago desde caja física rechaza forma != EFECTIVO y exige sesión abierta")
    void registrarPago_cajaFisica_validaEfectivoYSesion() {
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();
        SesionCaja sesion = SesionCaja.builder().id(33L).caja(caja).estado(EstadoCaja.ABIERTA).build();

        when(compraPagoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(compraRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(compra));
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);
        when(cuentaFondoService.obtenerYBloquearActivo(21L)).thenReturn(fondoCaja);
        when(cajaService.buscarPorCuentaFondoId(21L)).thenReturn(Optional.of(caja));

        BusinessException exForma = assertThrows(BusinessException.class, () -> service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 21L, FormaPago.TRANSFERENCIA, new BigDecimal("100.00"), null), usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exForma.getStatus());

        when(sesionCajaService.exigirSesionAbiertaPorCaja(caja)).thenReturn(sesion);
        when(compraPagoRepository.sumarPagosPorCompra(50L)).thenReturn(BigDecimal.ZERO);
        when(compraPagoRepository.save(any(CompraPago.class))).thenAnswer(inv -> inv.getArgument(0));

        CompraPagoResponse res = service.registrarPago(
                50L, new RegistrarCompraPagoRequest(UUID.randomUUID(), 21L, FormaPago.EFECTIVO, new BigDecimal("200.00"), null), usuario
        );
        assertEquals(33L, res.sesionCajaId());
    }
}