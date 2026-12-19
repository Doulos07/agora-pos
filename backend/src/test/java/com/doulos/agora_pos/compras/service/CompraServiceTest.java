package com.doulos.agora_pos.compras.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.compras.dto.AnularCompraRequest;
import com.doulos.agora_pos.compras.dto.CompraResponse;
import com.doulos.agora_pos.compras.dto.CrearCompraItemRequest;
import com.doulos.agora_pos.compras.dto.CrearCompraRequest;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.repository.CompraRepository;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.shared.enums.EstadoOperacion;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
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
class CompraServiceTest {

    @Mock private CompraRepository compraRepository;
    @Mock private ProveedorService proveedorService;
    @Mock private ProductoService productoService;
    @Mock private MovimientoStockService movimientoStockService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks
    private CompraService service;

    private Usuario usuario;
    private Proveedor proveedor;
    private Producto prodMenor;
    private Producto prodMayor;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Comprador").email("comp@agora.local").activo(true).build();
        proveedor = Proveedor.builder()
                .id(10L).razonSocial("Distri SA").telefono("221400").saldo(BigDecimal.ZERO).activo(true).build();
        prodMenor = Producto.builder()
                .id(5L).nombre("Fernet").unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("500.00")).precioVenta(new BigDecimal("900.00")).activo(true).build();
        prodMayor = Producto.builder()
                .id(12L).nombre("Azúcar").unidadMedida(UnidadMedida.KG)
                .precioCompra(new BigDecimal("200.00")).precioVenta(new BigDecimal("350.00")).activo(true).build();
    }

    @Test
    @DisplayName("RN-SEG-07: idempotencyKey repetida devuelve compra original sin re-procesar")
    void registrarCompra_idempotencia_devuelveExistente() {
        UUID key = UUID.randomUUID();
        Compra previa = Compra.iniciar(key, proveedor, usuario, "FAC-1");
        ReflectionTestUtils.setField(previa, "id", 50L);
        when(compraRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(previa));

        CompraResponse res = service.registrarCompra(
                new CrearCompraRequest(key, 10L, "FAC-1", List.of(new CrearCompraItemRequest(5L, BigDecimal.ONE, 1, BigDecimal.TEN))),
                usuario
        );

        assertEquals(50L, res.id());
        verifyNoInteractions(proveedorService, productoService, movimientoStockService, asientoContableService);
    }

    @Test
    @DisplayName("RN-COM-01: rechaza comprobante duplicado en compra CONFIRMADA del mismo proveedor con 409")
    void registrarCompra_comprobanteDuplicado_lanzaConflict() {
        UUID key = UUID.randomUUID();
        when(compraRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);
        when(compraRepository.existsByProveedorIdAndNroComprobanteAndEstado(10L, "FAC-001", EstadoOperacion.CONFIRMADA))
                .thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registrarCompra(
                new CrearCompraRequest(key, 10L, "  FAC-001  ", List.of(new CrearCompraItemRequest(5L, BigDecimal.ONE, 1, BigDecimal.TEN))),
                usuario
        ));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verifyNoInteractions(productoService, movimientoStockService, asientoContableService);
    }

    @Test
    @DisplayName("registrarCompra: bloquea productos en orden ascendente, convierte bultos y actualiza deuda/kardex/precio")
    void registrarCompra_valida_calculaBultosYActualizaTodo() {
        UUID key = UUID.randomUUID();
        when(compraRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);
        when(productoService.obtenerYBloquear(5L)).thenReturn(prodMenor);
        when(productoService.obtenerYBloquear(12L)).thenReturn(prodMayor);
        when(compraRepository.saveAndFlush(any(Compra.class))).thenAnswer(inv -> {
            Compra c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 100L);
            return c;
        });

        // Pasa ID 12 antes que ID 5 para verificar orden ascendente de locks
        CrearCompraRequest dto = new CrearCompraRequest(
                key, 10L, null,
                List.of(
                        new CrearCompraItemRequest(12L, new BigDecimal("2.500"), 1, new BigDecimal("100.0000")),
                        new CrearCompraItemRequest(5L, new BigDecimal("2"), 6, new BigDecimal("500.0000"))
                )
        );

        CompraResponse res = service.registrarCompra(dto, usuario);

        InOrder orden = inOrder(productoService);
        orden.verify(productoService).obtenerYBloquear(5L);
        orden.verify(productoService).obtenerYBloquear(12L);

        // 2.5*100 = 250.00 + (2*6)*500 = 6000.00 -> total 6250.00
        assertEquals(new BigDecimal("6250.00"), res.total());
        assertEquals(new BigDecimal("6250.00"), proveedor.getSaldo());
        verify(movimientoStockService, times(2)).registrarEntradaCompra(any(), any(), any(), eq(usuario));
        verify(productoService, times(2)).actualizarPrecioCompraDesdeCompra(any(), any(), eq(usuario));
        verify(asientoContableService).registrarDesdeOrigen(any(Compra.class), eq(usuario));
    }

    @Test
    @DisplayName("registrarCompra: rechaza producto inactivo (422), total en 0.00 (422) y decimales en UNIDAD (400)")
    void registrarCompra_reglasDeDominioYCasosLimite() {
        UUID key = UUID.randomUUID();
        when(compraRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);

        // Producto inactivo
        prodMenor.setActivo(false);
        when(productoService.obtenerYBloquear(5L)).thenReturn(prodMenor);
        BusinessException exInactivo = assertThrows(BusinessException.class, () -> service.registrarCompra(
                new CrearCompraRequest(key, 10L, null, List.of(new CrearCompraItemRequest(5L, BigDecimal.ONE, 1, BigDecimal.TEN))),
                usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exInactivo.getStatus());

        // Total en 0.00
        prodMenor.setActivo(true);
        BusinessException exCero = assertThrows(BusinessException.class, () -> service.registrarCompra(
                new CrearCompraRequest(key, 10L, null, List.of(new CrearCompraItemRequest(5L, BigDecimal.ONE, 1, BigDecimal.ZERO))),
                usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exCero.getStatus());

        // Cantidad fraccionaria para UNIDAD
        assertThrows(IllegalArgumentException.class, () -> service.registrarCompra(
                new CrearCompraRequest(key, 10L, null, List.of(new CrearCompraItemRequest(5L, new BigDecimal("1.5"), 1, BigDecimal.TEN))),
                usuario
        ));
    }

    @Test
    @DisplayName("RN-COM-04: anularCompra revierte stock, deuda y asiento si está PENDIENTE y bloquea si tiene pagos")
    void anularCompra_pendienteYConPagos() {
        Compra compra = Compra.iniciar(UUID.randomUUID(), proveedor, usuario, "FAC-9");
        ReflectionTestUtils.setField(compra, "id", 80L);
        compra.agregarItem(prodMenor, BigDecimal.ONE, 6, new BigDecimal("100.0000"));
        compra.calcularYValidarTotal();
        proveedor.registrarDeuda(compra.getTotal());

        when(compraRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(compra));
        when(proveedorService.obtenerYBloquear(10L)).thenReturn(proveedor);
        when(productoService.obtenerYBloquear(5L)).thenReturn(prodMenor);

        CompraResponse anulada = service.anularCompra(80L, new AnularCompraRequest("Error de carga"), usuario);

        assertEquals(EstadoOperacion.ANULADA, anulada.estado());
        assertEquals(0, BigDecimal.ZERO.compareTo(proveedor.getSaldo()));
        verify(movimientoStockService).registrarAnulacionCompra(eq(prodMenor), eq(new BigDecimal("6.000")), any(), eq(usuario));
        verify(asientoContableService).revertirPorOrigen(TipoOrigenAsiento.COMPRA, 80L, usuario, "Error de carga");

        // Ya anulada -> 409
        BusinessException exYaAnulada = assertThrows(BusinessException.class, () ->
                service.anularCompra(80L, new AnularCompraRequest("Otra vez"), usuario)
        );
        assertEquals(HttpStatus.CONFLICT, exYaAnulada.getStatus());

        // Compra con pago parcial -> 409
        Compra conPago = Compra.iniciar(UUID.randomUUID(), proveedor, usuario, "FAC-10");
        ReflectionTestUtils.setField(conPago, "id", 81L);
        conPago.agregarItem(prodMenor, BigDecimal.ONE, 2, new BigDecimal("100.0000"));
        conPago.calcularYValidarTotal();
        conPago.aplicarPago(BigDecimal.ZERO, new BigDecimal("50.00"));
        when(compraRepository.findByIdForUpdate(81L)).thenReturn(Optional.of(conPago));

        BusinessException exPagada = assertThrows(BusinessException.class, () ->
                service.anularCompra(81L, new AnularCompraRequest("Anular con pago"), usuario)
        );
        assertEquals(HttpStatus.CONFLICT, exPagada.getStatus());
    }
}