package com.doulos.agora_pos.clientes.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.clientes.dto.cobro.CobroClienteResponse;
import com.doulos.agora_pos.clientes.dto.cobro.RegistrarCobroClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.entity.CobroCliente;
import com.doulos.agora_pos.clientes.repository.CobroClienteRepository;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
class CobroClienteServiceTest {

    @Mock private CobroClienteRepository cobroClienteRepository;
    @Mock private ClienteService clienteService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private CajaService cajaService;
    @Mock private SesionCajaService sesionCajaService;
    @Mock private AsientoContableService asientoContableService;

    @InjectMocks
    private CobroClienteService service;

    private Usuario usuario;
    private Cliente cliente;
    private CuentaContable ccCaja;
    private CuentaContable ccBanco;
    private CuentaContable ccDeudores;
    private CuentaFondo fondoCaja;
    private CuentaFondo fondoBanco;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Cajero").email("caj@agora.local").activo(true).build();
        cliente = Cliente.builder()
                .id(5L).dni("38111222").nombreCompleto("Juan Pérez")
                .limiteCredito(new BigDecimal("5000.00")).saldo(new BigDecimal("1000.00")).activo(true)
                .build();

        ccCaja = crearCuenta(1L, "1.1.01", "Caja 1");
        ccBanco = crearCuenta(2L, "1.1.02", "Banco");
        ccDeudores = crearCuenta(3L, "1.1.03", "Deudores");

        fondoCaja = CuentaFondo.builder()
                .id(10L).nombre("Fondo Caja 1").tipo(TipoCuentaFondo.EFECTIVO).cuentaContable(ccCaja).activo(true).build();
        fondoBanco = CuentaFondo.builder()
                .id(20L).nombre("Banco Galicia").tipo(TipoCuentaFondo.BANCO).cuentaContable(ccBanco).activo(true).build();
    }

    @Test
    @DisplayName("RN-SEG-07: idempotencyKey duplicada devuelve cobro existente sin re-acreditar")
    void registrarCobro_idempotencia_devuelveExistente() {
        UUID key = UUID.randomUUID();
        CobroCliente previo = CobroCliente.crear(
                key, cliente, fondoBanco, FormaPago.TRANSFERENCIA, usuario, null,
                new BigDecimal("300.00"), "TRF-1", null
        );
        ReflectionTestUtils.setField(previo, "id", 77L);
        when(cobroClienteRepository.findByIdempotencyKey(key)).thenReturn(Optional.of(previo));

        CobroClienteResponse res = service.registrarCobro(
                new RegistrarCobroClienteRequest(key, 5L, 20L, FormaPago.TRANSFERENCIA, new BigDecimal("300.00"), "TRF-1", null),
                usuario
        );

        assertEquals(77L, res.id());
        verifyNoInteractions(clienteService, cuentaFondoService, asientoContableService);
        verify(cobroClienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("registrarCobro: cobro bancario sin sesión acredita fondo, descuenta deuda y genera partidas")
    void registrarCobro_fondoBancario_actualizaSaldosYPartidas() {
        UUID key = UUID.randomUUID();
        when(cobroClienteRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(clienteService.obtenerYBloquear(5L)).thenReturn(cliente);
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoBanco);
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        when(cobroClienteRepository.save(any(CobroCliente.class))).thenAnswer(inv -> {
            CobroCliente c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 12L);
            return c;
        });

        CobroClienteResponse res = service.registrarCobro(
                new RegistrarCobroClienteRequest(key, 5L, 20L, FormaPago.TRANSFERENCIA, new BigDecimal("1200.00"), "  TRF-99  ", "  "),
                usuario
        );

        assertEquals(12L, res.id());
        assertNull(res.sesionCajaId());
        assertEquals("TRF-99", res.comprobantePago());
        assertNull(res.observacion());
        // RN-FIA-03: 1000 - 1200 = -200 (saldo a favor)
        assertEquals(0, new BigDecimal("-200.00").compareTo(res.saldoClienteResultante()));
        verify(cuentaFondoService).acreditar(fondoBanco, new BigDecimal("1200.00"));

        ArgumentCaptor<CobroCliente> captor = ArgumentCaptor.forClass(CobroCliente.class);
        verify(asientoContableService).registrarDesdeOrigen(captor.capture(), eq(usuario));
        List<PartidaContable> partidas = captor.getValue().generarPartidas(concepto -> {
            assertEquals(ConceptoContable.DEUDORES, concepto);
            return ccDeudores;
        });
        assertEquals(ccBanco, partidas.get(0).cuenta());
        assertEquals(new BigDecimal("1200.00"), partidas.get(0).debe());
        assertEquals(ccDeudores, partidas.get(1).cuenta());
        assertEquals(new BigDecimal("1200.00"), partidas.get(1).haber());
    }

    @Test
    @DisplayName("RN-FIA-04 y RN-CAJ-02: cobro en caja física con EFECTIVO vincula la sesión abierta")
    void registrarCobro_cajaFisicaEfectivo_vinculaSesionAbierta() {
        UUID key = UUID.randomUUID();
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();
        SesionCaja sesion = SesionCaja.builder().id(44L).caja(caja).estado(EstadoCaja.ABIERTA).build();

        when(cobroClienteRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(clienteService.obtenerYBloquear(5L)).thenReturn(cliente);
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.of(caja));
        when(sesionCajaService.exigirSesionAbiertaPorCaja(caja)).thenReturn(sesion);
        when(cobroClienteRepository.save(any(CobroCliente.class))).thenAnswer(inv -> inv.getArgument(0));

        CobroClienteResponse res = service.registrarCobro(
                new RegistrarCobroClienteRequest(key, 5L, 10L, FormaPago.EFECTIVO, new BigDecimal("400.00"), null, "Pago parcial"),
                usuario
        );

        assertEquals(44L, res.sesionCajaId());
        assertEquals(0, new BigDecimal("600.00").compareTo(res.saldoClienteResultante()));
    }

    @ParameterizedTest
    @EnumSource(value = FormaPago.class, names = {"TRANSFERENCIA", "DEBITO", "CREDITO", "QR", "CHEQUE"})
    @DisplayName("RN-FIA-04: cobro en caja física con formaPago != EFECTIVO responde 422")
    void registrarCobro_cajaFisicaNoEfectivo_lanzaUnprocessable(FormaPago formaInvalida) {
        UUID key = UUID.randomUUID();
        Caja caja = Caja.builder().id(1L).nombre("Caja 1").cuentaFondo(fondoCaja).activo(true).build();

        when(cobroClienteRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.of(caja));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registrarCobro(
                new RegistrarCobroClienteRequest(key, 5L, 10L, formaInvalida, new BigDecimal("100.00"), null, null),
                usuario
        ));

        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
        verify(cobroClienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("registrarCobro: rechaza EFECTIVO en fondo bancario/billetera y TRANSFERENCIA en fondo efectivo con 422")
    void registrarCobro_formaPagoIncompatibleConFondo_lanzaUnprocessable() {
        UUID key1 = UUID.randomUUID();
        when(cobroClienteRepository.findByIdempotencyKey(key1)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoBanco);

        BusinessException exEfectivoEnBanco = assertThrows(BusinessException.class, () -> service.registrarCobro(
                new RegistrarCobroClienteRequest(key1, 5L, 20L, FormaPago.EFECTIVO, new BigDecimal("100.00"), null, null),
                usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exEfectivoEnBanco.getStatus());

        UUID key2 = UUID.randomUUID();
        when(cobroClienteRepository.findByIdempotencyKey(key2)).thenReturn(Optional.empty());
        when(cajaService.buscarPorCuentaFondoId(10L)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);

        BusinessException exTransferEnEfectivo = assertThrows(BusinessException.class, () -> service.registrarCobro(
                new RegistrarCobroClienteRequest(key2, 5L, 10L, FormaPago.TRANSFERENCIA, new BigDecimal("100.00"), null, null),
                usuario
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, exTransferEnEfectivo.getStatus());
    }

    @Test
    @DisplayName("registrarCobro: bloquea cobro a cliente inactivo con 422")
    void registrarCobro_clienteInactivo_lanzaUnprocessable() {
        Cliente inactivo = Cliente.builder()
                .id(6L).dni("39111222").nombreCompleto("Baja")
                .limiteCredito(BigDecimal.ZERO).saldo(BigDecimal.ZERO).activo(false).build();
        UUID key = UUID.randomUUID();

        when(cobroClienteRepository.findByIdempotencyKey(key)).thenReturn(Optional.empty());
        // Orden anti-deadlock: resuelve sesión/fondo antes de bloquear al cliente
        when(cajaService.buscarPorCuentaFondoId(20L)).thenReturn(Optional.empty());
        when(cuentaFondoService.obtenerYBloquearActivo(20L)).thenReturn(fondoBanco);
        when(clienteService.obtenerYBloquear(6L)).thenReturn(inactivo);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.registrarCobro(
                new RegistrarCobroClienteRequest(key, 6L, 20L, FormaPago.TRANSFERENCIA, new BigDecimal("50.00"), null, null),
                usuario
        ));

        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
        verify(cuentaFondoService, never()).acreditar(any(), any());
        verify(cobroClienteRepository, never()).save(any());
        verifyNoInteractions(asientoContableService);
    }

    @Test
    @DisplayName("listarPorCliente: valida existencia previa del cliente y devuelve cobros")
    void listarPorCliente_validaExistenciaYLista() {
        when(cobroClienteRepository.findByClienteIdOrderByFechaDesc(5L)).thenReturn(List.of());

        List<CobroClienteResponse> res = service.listarPorCliente(5L);

        assertTrue(res.isEmpty());
        verify(clienteService).obtener(5L);
    }

    private CuentaContable crearCuenta(Long id, String codigo, String nombre) {
        return CuentaContable.builder()
                .id(id).codigo(codigo).nombre(nombre)
                .tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true)
                .build();
    }
}