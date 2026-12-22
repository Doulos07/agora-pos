package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.entity.movimiento.AporteFondo;
import com.doulos.agora_pos.caja.repository.MovimientoFondoRepository;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimientoFondoServiceTest {

    @Mock private MovimientoFondoRepository movimientoFondoRepository;
    @Mock private CajaService cajaService;
    @Mock private SesionCajaService sesionCajaService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private CuentaContableService cuentaContableService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks
    private MovimientoFondoService service;

    private Usuario usuario;
    private CuentaContable ccOrigen;
    private CuentaContable ccDestino;
    private CuentaContable ccPatrimonio;
    private CuentaContable ccEgreso;
    private CuentaContable ccIngreso;
    private CuentaFondo fondoMenor;
    private CuentaFondo fondoMayor;

    @BeforeEach
    void setUp() {
        Permiso permGestionar = Permiso.builder().id(1L).codigo("cajas:gestionar").modulo("CAJAS").build();
        Rol rolTesorero = Rol.builder().id(1L).nombre("ADMIN").permisos(Set.of(permGestionar)).build();
        usuario = Usuario.builder()
                .id(1L).nombreCompleto("Tesorero").email("tes@agora.local").activo(true)
                .roles(Set.of(rolTesorero)).build();
        ccOrigen = crearCuenta(1L, "1.1.01.01", "Caja Fuerte", TipoCuentaContable.ACTIVO);
        ccDestino = crearCuenta(2L, "1.1.01.02", "Caja 1", TipoCuentaContable.ACTIVO);
        ccPatrimonio = crearCuenta(3L, "3.1.01", "Capital", TipoCuentaContable.PATRIMONIO_NETO);
        ccEgreso = crearCuenta(4L, "5.1.01", "Gastos Varios", TipoCuentaContable.EGRESO);
        ccIngreso = crearCuenta(5L, "4.2.01", "Otros Ingresos", TipoCuentaContable.INGRESO);

        fondoMenor = CuentaFondo.builder()
                .id(10L).nombre("Caja Fuerte").tipo(TipoCuentaFondo.EFECTIVO)
                .cuentaContable(ccOrigen).saldoActual(new BigDecimal("5000.00")).activo(true).build();
        fondoMayor = CuentaFondo.builder()
                .id(20L).nombre("Caja 1").tipo(TipoCuentaFondo.EFECTIVO)
                .cuentaContable(ccDestino).saldoActual(new BigDecimal("1000.00")).activo(true).build();
    }

    @Test
    @DisplayName("RN-SEG-07: idempotencyKey repetida devuelve el movimiento original sin duplicar impacto")
    void registrarMovimiento_idempotencia_devuelveExistente() {
        UUID key = UUID.randomUUID();
        AporteFondo previo = new AporteFondo(key, fondoMenor, ccPatrimonio, null, usuario, new BigDecimal("500.00"), "Previo");
        when(movimientoFondoRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(previo));

        MovimientoFondoResponse res = service.registrarMovimiento(
                new MovimientoFondoRequest(key, TipoMovimientoFondo.APORTE, null, 10L, 3L, new BigDecimal("500.00"), "Previo"),
                usuario
        );

        assertEquals(key, res.idempotencyKey());
        verifyNoInteractions(cuentaFondoService, asientoContableService);
        verify(movimientoFondoRepository, never()).save(any());
    }

    @Test
    @DisplayName("TRANSFERENCIA: bloquea fondos en orden ascendente de ID (anti-deadlock) y emite partidas")
    void registrarMovimiento_transferencia_bloqueaEnOrdenAscendenteEImpactaSaldos() {
        UUID key = UUID.randomUUID();
        // Origen (20) > Destino (10) para verificar que primero bloquea 10 y luego 20
        MovimientoFondoRequest dto = new MovimientoFondoRequest(
                key, TipoMovimientoFondo.TRANSFERENCIA, 20L, 10L, null, new BigDecimal("400.00"), "Retiro a caja fuerte"
        );
        when(movimientoFondoRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoMenor);
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoMayor);
        when(cajaService.buscarPorCuentaFondoId(anyLong())).thenReturn(Optional.empty());
        when(movimientoFondoRepository.save(any(MovimientoFondo.class))).thenAnswer(inv -> inv.getArgument(0));

        MovimientoFondoResponse res = service.registrarMovimiento(dto, usuario);

        InOrder orden = inOrder(cuentaFondoService);
        orden.verify(cuentaFondoService).obtenerYBloquearActivo(10L);
        orden.verify(cuentaFondoService).obtenerYBloquearActivo(20L);

        assertEquals(TipoMovimientoFondo.TRANSFERENCIA, res.tipo());
        assertEquals(0, new BigDecimal("600.00").compareTo(fondoMayor.getSaldoActual()));
        assertEquals(0, new BigDecimal("5400.00").compareTo(fondoMenor.getSaldoActual()));

        ArgumentCaptor<MovimientoFondo> captor = ArgumentCaptor.forClass(MovimientoFondo.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        List<PartidaContable> partidas = captor.getValue().generarPartidas(null);
        assertEquals(ccOrigen, partidas.get(0).cuenta());
        assertEquals(new BigDecimal("400.00"), partidas.get(0).debe());
        assertEquals(ccDestino, partidas.get(1).cuenta());
        assertEquals(new BigDecimal("400.00"), partidas.get(1).haber());
    }

    @Test
    @DisplayName("TRANSFERENCIA entre dos cajas físicas responde 409 Conflict")
    void registrarMovimiento_transferenciaEntreDosCajasFisicas_lanzaConflict() {
        UUID key = UUID.randomUUID();
        Caja caja1 = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoMenor).activo(true).build();
        Caja caja2 = Caja.builder().id(2L).nombre("Caja 2").cuentaFondo(fondoMayor).activo(true).build();

        when(movimientoFondoRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.of(caja1));
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.of(caja2));
        when(sesionCajaService.exigirSesionAbiertaPorCaja(caja1))
                .thenReturn(SesionCaja.builder().id(1L).caja(caja1).estado(EstadoCaja.ABIERTA).build());
        when(sesionCajaService.exigirSesionAbiertaPorCaja(caja2))
                .thenReturn(SesionCaja.builder().id(2L).caja(caja2).estado(EstadoCaja.ABIERTA).build());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(key, TipoMovimientoFondo.TRANSFERENCIA, 10L, 20L, null, new BigDecimal("100.00"), "Directo"),
                usuario
        ));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(movimientoFondoRepository, never()).save(any());
    }

    @Test
    @DisplayName("GASTO e INGRESO: impactan saldo y validan tipo exacto de contrapartida contable")
    void registrarMovimiento_gastoEIngreso_saldosYContrapartida() {
        UUID k1 = UUID.randomUUID();
        when(movimientoFondoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoMenor);
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.empty());
        when(movimientoFondoRepository.save(any(MovimientoFondo.class))).thenAnswer(inv -> inv.getArgument(0));

        // GASTO con contrapartida EGRESO válida
        when(cuentaContableService.obtenerEntidadActivaEImputable(4L)).thenReturn(ccEgreso);
        service.registrarMovimiento(
                new MovimientoFondoRequest(k1, TipoMovimientoFondo.GASTO, 10L, null, 4L, new BigDecimal("350.00"), "Artículos limpieza"),
                usuario
        );
        assertEquals(0, new BigDecimal("4650.00").compareTo(fondoMenor.getSaldoActual()));

        // INGRESO con contrapartida INGRESO válida
        UUID k2 = UUID.randomUUID();
        when(cuentaContableService.obtenerEntidadActivaEImputable(5L)).thenReturn(ccIngreso);
        service.registrarMovimiento(
                new MovimientoFondoRequest(k2, TipoMovimientoFondo.INGRESO, null, 10L, 5L, new BigDecimal("250.00"), "Venta cartón"),
                usuario
        );
        assertEquals(0, new BigDecimal("4900.00").compareTo(fondoMenor.getSaldoActual()));

        // RETIRO con contrapartida de tipo incorrecto (EGRESO en vez de PATRIMONIO_NETO)
        UUID k3 = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(k3, TipoMovimientoFondo.RETIRO, 10L, null, 4L, new BigDecimal("100.00"), "Retiro mal"),
                usuario
        ));
    }

    @Test
    @DisplayName("Validación de extremos: rechaza mismo origen/destino y combinaciones inválidas por tipo")
    void registrarMovimiento_extremosInvalidos_lanzanIllegalArgument() {
        when(movimientoFondoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());

        // Transferencia al mismo fondo
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.TRANSFERENCIA, 10L, 10L, null, new BigDecimal("50.00"), "Auto"),
                usuario
        ));
        // Transferencia con contrapartida
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.TRANSFERENCIA, 10L, 20L, 3L, new BigDecimal("50.00"), "Con cuenta"),
                usuario
        ));
        // Aporte con origen o sin contrapartida
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.APORTE, 10L, 20L, 3L, new BigDecimal("50.00"), "Con origen"),
                usuario
        ));
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.APORTE, null, 20L, null, new BigDecimal("50.00"), "Sin cuenta"),
                usuario
        ));
        // Gasto con destino
        assertThrows(IllegalArgumentException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.GASTO, 10L, 20L, 4L, new BigDecimal("50.00"), "Con destino"),
                usuario
        ));
    }

    @Test
    @DisplayName("RETIRO: debita origen y genera partida Debe PATRIMONIO_NETO / Haber fondo")
    void registrarMovimiento_retiro_debitaYContabiliza() {
        UUID key = UUID.randomUUID();
        when(movimientoFondoRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoMenor);
        when(cuentaContableService.obtenerEntidadActivaEImputable(3L)).thenReturn(ccPatrimonio);
        when(movimientoFondoRepository.save(any(MovimientoFondo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarMovimiento(
                new MovimientoFondoRequest(key, TipoMovimientoFondo.RETIRO, 10L, null, 3L, new BigDecimal("1000.00"), "Retiro socio"),
                usuario
        );

        assertEquals(0, new BigDecimal("4000.00").compareTo(fondoMenor.getSaldoActual()));
        ArgumentCaptor<MovimientoFondo> captor = ArgumentCaptor.forClass(MovimientoFondo.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        List<PartidaContable> partidas = captor.getValue().generarPartidas(null);
        assertEquals(ccPatrimonio, partidas.get(0).cuenta());
        assertEquals(ccOrigen, partidas.get(1).cuenta());
    }

    @Test
    @DisplayName("RBAC: cajero solo puede registrar GASTO/TRANSFERENCIA en caja física abierta y se bloquea tesorería (403)")
    void registrarMovimiento_permisosCajero_bloqueaTesoreriaYPermiteCajaFisica() {
        Permiso permOperar = Permiso.builder().id(2L).codigo("cajas:operar").modulo("CAJAS").build();
        Rol rolCajero = Rol.builder().id(2L).nombre("CAJERO").permisos(Set.of(permOperar)).build();
        Usuario cajero = Usuario.builder()
                .id(2L).nombreCompleto("Cajero").email("caj@agora.local").activo(true)
                .roles(Set.of(rolCajero)).build();

        when(movimientoFondoRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());

        // APORTE y RETIRO bloqueados para cajero antes de tocar BD
        assertThrows(AccessDeniedException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.APORTE, null, 10L, 3L, new BigDecimal("100.00"), "Aporte"),
                cajero
        ));
        assertThrows(AccessDeniedException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.RETIRO, 10L, null, 3L, new BigDecimal("100.00"), "Retiro"),
                cajero
        ));

        // TRANSFERENCIA entre fondos de tesorería (sin caja física) bloqueada para cajero
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.TRANSFERENCIA, 10L, 20L, null, new BigDecimal("100.00"), "Tesorería"),
                cajero
        ));

        // GASTO desde caja física con sesión abierta permitido para cajero
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoMenor).activo(true).build();
        SesionCaja sesion = SesionCaja.builder().id(5L).caja(caja).estado(EstadoCaja.ABIERTA).build();
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.of(caja));
        when(sesionCajaService.exigirSesionAbiertaPorCaja(caja)).thenReturn(sesion);
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoMenor);
        when(cuentaContableService.obtenerEntidadActivaEImputable(4L)).thenReturn(ccEgreso);
        when(movimientoFondoRepository.save(any(MovimientoFondo.class))).thenAnswer(inv -> inv.getArgument(0));

        MovimientoFondoResponse ok = service.registrarMovimiento(
                new MovimientoFondoRequest(UUID.randomUUID(), TipoMovimientoFondo.GASTO, 10L, null, 4L, new BigDecimal("50.00"), "Gasto caja"),
                cajero
        );
        assertEquals(5L, ok.sesionCajaId());
    }

    private CuentaContable crearCuenta(Long id, String codigo, String nombre, TipoCuentaContable tipo) {
        return CuentaContable.builder()
                .id(id).codigo(codigo).nombre(nombre).tipo(tipo).imputable(true).activo(true).build();
    }
}