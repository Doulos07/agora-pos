package com.doulos.agora_pos.stock.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.stock.dto.MovimientoStockResponse;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.dto.RegistrarMermaRequest;
import com.doulos.agora_pos.stock.entity.MovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.entity.enums.TipoMovimientoStock;
import com.doulos.agora_pos.stock.repository.MovimientoStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimientoStockServiceTest {

    @Mock private MovimientoStockRepository repository;
    @Mock private ProductoService productoService;
    @Mock private ConfiguracionLocalService configuracionLocalService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks private MovimientoStockService service;

    private Usuario usuario;
    private Producto productoUnidad;
    private Producto productoSinControl;
    private CuentaContable ccMercaderias;
    private CuentaContable ccAjustes;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Encargado").email("enc@agora.local").activo(true).build();
        productoUnidad = Producto.builder()
                .id(10L).nombre("Yerba 1kg").unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(new BigDecimal("1500.00")).precioVenta(new BigDecimal("2500.00"))
                .controlaStock(true).stockActual(new BigDecimal("10.000")).activo(true)
                .build();
        productoSinControl = Producto.builder()
                .id(20L).nombre("Bolsa camiseta").unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(BigDecimal.ZERO).precioVenta(BigDecimal.TEN)
                .controlaStock(false).stockActual(BigDecimal.ZERO).activo(true)
                .build();

        ccMercaderias = CuentaContable.builder()
                .id(1L).codigo("1.1.04").nombre("Mercaderías").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        ccAjustes = CuentaContable.builder()
                .id(2L).codigo("5.1.02").nombre("Ajustes Stock").tipo(TipoCuentaContable.EGRESO).imputable(true).activo(true).build();
    }

    @Test
    @DisplayName("registrarMerma: descuenta stock y emite asiento Debe AJUSTES_STOCK / Haber MERCADERIAS")
    void registrarMerma_conCostoPositivo_descuentaYContabiliza() {
        when(productoService.obtenerYBloquear(10L)).thenReturn(productoUnidad);
        when(configuracionLocalService.permiteStockNegativo()).thenReturn(false);
        when(repository.save(any(MovimientoStock.class))).thenAnswer(inv -> inv.getArgument(0));

        MovimientoStockResponse res = service.registrarMerma(
                new RegistrarMermaRequest(10L, new BigDecimal("2"), "Paquetes rotos"), usuario
        );

        assertEquals(TipoMovimientoStock.MERMA, res.tipo());
        assertEquals(DireccionMovimientoStock.SALIDA, res.direccion());
        assertEquals(new BigDecimal("8.000"), productoUnidad.getStockActual());

        ArgumentCaptor<MovimientoStock> captor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));

        List<PartidaContable> partidas = captor.getValue().generarPartidas(
                c -> c == ConceptoContable.MERCADERIAS ? ccMercaderias : ccAjustes
        );
        assertEquals(ccAjustes, partidas.get(0).cuenta());
        assertEquals(new BigDecimal("3000.00"), partidas.get(0).debe());
        assertEquals(ccMercaderias, partidas.get(1).cuenta());
        assertEquals(new BigDecimal("3000.00"), partidas.get(1).haber());
    }

    @Test
    @DisplayName("registrarAjuste ENTRADA: incrementa stock y emite asiento Debe MERCADERIAS / Haber AJUSTES_STOCK")
    void registrarAjuste_entrada_incrementaYContabiliza() {
        when(productoService.obtenerYBloquear(10L)).thenReturn(productoUnidad);
        when(configuracionLocalService.permiteStockNegativo()).thenReturn(false);
        when(repository.save(any(MovimientoStock.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarAjuste(
                new RegistrarAjusteStockRequest(10L, DireccionMovimientoStock.ENTRADA, new BigDecimal("3"), "Sobrante inventario"),
                usuario
        );

        assertEquals(new BigDecimal("13.000"), productoUnidad.getStockActual());

        ArgumentCaptor<MovimientoStock> captor = ArgumentCaptor.forClass(MovimientoStock.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        List<PartidaContable> partidas = captor.getValue().generarPartidas(
                c -> c == ConceptoContable.MERCADERIAS ? ccMercaderias : ccAjustes
        );
        assertEquals(ccMercaderias, partidas.get(0).cuenta());
        assertEquals(new BigDecimal("4500.00"), partidas.get(0).debe());
        assertEquals(ccAjustes, partidas.get(1).cuenta());
        assertEquals(new BigDecimal("4500.00"), partidas.get(1).haber());
    }

    @Test
    @DisplayName("RN-CON-04: ajuste sobre producto con precioCompra = 0 no emite asiento contable")
    void registrarAjuste_costoCero_noEmiteAsiento() {
        Producto sinCosto = Producto.builder()
                .id(11L).nombre("Muestra").unidadMedida(UnidadMedida.UNIDAD)
                .precioCompra(BigDecimal.ZERO).precioVenta(BigDecimal.ZERO)
                .controlaStock(true).stockActual(BigDecimal.ZERO).activo(true)
                .build();
        when(productoService.obtenerYBloquear(11L)).thenReturn(sinCosto);
        when(configuracionLocalService.permiteStockNegativo()).thenReturn(false);
        when(repository.save(any(MovimientoStock.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarAjuste(
                new RegistrarAjusteStockRequest(11L, DireccionMovimientoStock.ENTRADA, BigDecimal.ONE, "Alta muestra"),
                usuario
        );

        assertEquals(new BigDecimal("1.000"), sinCosto.getStockActual());
        verifyNoInteractions(asientoContableService);
    }

    @Test
    @DisplayName("Ajustes manuales: rechaza producto sin control de stock (422), decimales en UNIDAD (400) y falta de stock")
    void ajustesManuales_validacionesYCasosLimite() {
        when(productoService.obtenerYBloquear(20L)).thenReturn(productoSinControl);
        BusinessException ex = assertThrows(BusinessException.class, () ->
                service.registrarMerma(new RegistrarMermaRequest(20L, BigDecimal.ONE, "Rotura"), usuario)
        );
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());

        when(productoService.obtenerYBloquear(10L)).thenReturn(productoUnidad);
        assertThrows(IllegalArgumentException.class, () ->
                service.registrarMerma(new RegistrarMermaRequest(10L, new BigDecimal("1.5"), "Fracción"), usuario)
        );

        // Excede stock actual (10) con permiteStockNegativo = false
        when(configuracionLocalService.permiteStockNegativo()).thenReturn(false);
        assertThrows(IllegalStateException.class, () ->
                service.registrarMerma(new RegistrarMermaRequest(10L, new BigDecimal("11"), "Exceso"), usuario)
        );
    }

    @Test
    @DisplayName("RN-STK-08: métodos internos devuelven Optional.empty() si controlaStock = false y guardan si true")
    void metodosInternos_controlaStockTrueYFalse() {
        assertTrue(service.registrarSalidaVenta(productoSinControl, BigDecimal.ONE, 1L, usuario).isEmpty());
        assertTrue(service.registrarAnulacionVenta(productoSinControl, BigDecimal.ONE, 1L, usuario).isEmpty());
        assertTrue(service.registrarDevolucionCliente(productoSinControl, BigDecimal.ONE, 1L, usuario).isEmpty());
        assertTrue(service.registrarEntradaCompra(productoSinControl, BigDecimal.ONE, 1L, usuario).isEmpty());
        assertTrue(service.registrarAnulacionCompra(productoSinControl, BigDecimal.ONE, 1L, usuario).isEmpty());
        verifyNoInteractions(repository);

        when(configuracionLocalService.permiteStockNegativo()).thenReturn(true);
        when(repository.save(any(MovimientoStock.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<MovimientoStock> salida = service.registrarSalidaVenta(productoUnidad, new BigDecimal("4"), 99L, usuario);
        assertTrue(salida.isPresent());
        assertEquals(new BigDecimal("6.000"), productoUnidad.getStockActual());
        assertEquals(99L, salida.get().getVentaItemId());
    }
}