package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.repository.SesionCajaRepository;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SesionCajaServiceTest {

    @Mock
    private SesionCajaRepository sesionCajaRepository;

    @Mock
    private CajaService cajaService;

    @Mock
    private ConfiguracionLocalService configuracionLocalService;

    @Mock
    private CuentaFondoService cuentaFondoService;

    @Mock
    private AsientoContableService asientoContableService;

    @InjectMocks
    private SesionCajaService sesionCajaService;

    private Usuario cajero;
    private CuentaFondo fondoCaja;
    private Caja caja;

    @BeforeEach
    void setUp() {
        cajero = Usuario.builder()
                .id(1L)
                .nombreCompleto("Cajero Turno Mañana")
                .email("cajero@agora.local")
                .passwordHash("hash")
                .activo(true)
                .build();

        CuentaContable cuentaContable = CuentaContable.builder()
                .id(100L)
                .codigo("1.1.01.01")
                .nombre("Caja 1")
                .tipo(TipoCuentaContable.ACTIVO)
                .imputable(true)
                .activo(true)
                .build();

        fondoCaja = CuentaFondo.builder()
                .id(10L)
                .nombre("Fondo Caja 1")
                .tipo(TipoCuentaFondo.EFECTIVO)
                .cuentaContable(cuentaContable)
                .saldoActual(new BigDecimal("1000.00"))
                .activo(true)
                .build();

        caja = Caja.builder()
                .id(5L)
                .nombre("Caja 1")
                .ubicacion("Mostrador")
                .cuentaFondo(fondoCaja)
                .activo(true)
                .build();
    }

    @Test
    @DisplayName("abrirSesion: monto inicial igual al fondo abre sesión ABIERTA")
    void abrirSesion_montoCoincideConFondo_abreSesion() {
        when(cajaService.obtenerCajaParaApertura(5L)).thenReturn(caja);
        when(sesionCajaRepository.existsByCajaIdAndEstado(5L, EstadoCaja.ABIERTA)).thenReturn(false);
        when(sesionCajaRepository.save(any(SesionCaja.class))).thenAnswer(inv -> inv.getArgument(0));

        SesionCajaOperativaResponse res = sesionCajaService.abrirSesion(
                new CrearSesionCajaRequest(5L, new BigDecimal("1000.00")), cajero
        );

        assertEquals(5L, res.cajaId());
        assertEquals("Caja 1", res.cajaNombre());
        assertEquals(EstadoCaja.ABIERTA, res.estado());
        assertEquals(0, new BigDecimal("1000.00").compareTo(res.montoInicial()));
        verify(sesionCajaRepository).save(any(SesionCaja.class));
    }

    @Test
    @DisplayName("RN-CAJ-01: abrirSesion rechaza con 409 si la caja ya tiene sesión abierta")
    void abrirSesion_cajaYaAbierta_lanzaConflict() {
        when(cajaService.obtenerCajaParaApertura(5L)).thenReturn(caja);
        when(sesionCajaRepository.existsByCajaIdAndEstado(5L, EstadoCaja.ABIERTA)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () ->
                sesionCajaService.abrirSesion(new CrearSesionCajaRequest(5L, new BigDecimal("1000.00")), cajero)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(sesionCajaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-CAJ-08: abrirSesion rechaza con 422 si monto inicial difiere del saldo del fondo")
    void abrirSesion_montoNoCoincideConFondo_lanzaUnprocessable() {
        when(cajaService.obtenerCajaParaApertura(5L)).thenReturn(caja);
        when(sesionCajaRepository.existsByCajaIdAndEstado(5L, EstadoCaja.ABIERTA)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () ->
                sesionCajaService.abrirSesion(new CrearSesionCajaRequest(5L, new BigDecimal("850.00")), cajero)
        );

        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, ex.getStatus());
        verify(sesionCajaRepository, never()).save(any());
    }

    @Test
    @DisplayName("cerrarSesion: arqueo exacto cierra sin ajustar fondo ni emitir asiento")
    void cerrarSesion_arqueoExacto_noAjustaFondoNiGeneraAsiento() {
        SesionCaja sesion = crearSesionAbierta(20L);
        when(sesionCajaRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(sesion));
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(sesionCajaRepository.save(sesion)).thenReturn(sesion);

        SesionCajaOperativaResponse res = sesionCajaService.cerrarSesion(
                20L, new CerrarSesionCajaRequest(new BigDecimal("1000.00")), cajero
        );

        assertEquals(EstadoCaja.CERRADA, res.estado());
        assertEquals(0, new BigDecimal("1000.00").compareTo(res.efectivoDeclarado()));
        assertNotNull(res.fechaCierre());
        verify(cuentaFondoService, never()).acreditar(any(), any());
        verify(cuentaFondoService, never()).debitar(any(), any());
        verify(asientoContableService, never()).registrarDesdeOrigen(any(), any());
    }

    @Test
    @DisplayName("RN-CAJ-03: cerrarSesion con sobrante acredita diferencia y genera asiento")
    void cerrarSesion_conSobrante_acreditaFondoYRegistraAsiento() {
        SesionCaja sesion = crearSesionAbierta(21L);
        when(sesionCajaRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(sesion));
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(sesionCajaRepository.save(sesion)).thenReturn(sesion);

        sesionCajaService.cerrarSesion(21L, new CerrarSesionCajaRequest(new BigDecimal("1075.50")), cajero);

        verify(cuentaFondoService).acreditar(fondoCaja, new BigDecimal("75.50"));
        verify(cuentaFondoService, never()).debitar(any(), any());
        verify(asientoContableService).registrarDesdeOrigen(sesion, cajero);
    }

    @Test
    @DisplayName("RN-CAJ-03: cerrarSesion con faltante debita valor absoluto y genera asiento")
    void cerrarSesion_conFaltante_debitaFondoYRegistraAsiento() {
        SesionCaja sesion = crearSesionAbierta(22L);
        when(sesionCajaRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(sesion));
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);
        when(sesionCajaRepository.save(sesion)).thenReturn(sesion);

        sesionCajaService.cerrarSesion(22L, new CerrarSesionCajaRequest(new BigDecimal("920.00")), cajero);

        verify(cuentaFondoService).debitar(fondoCaja, new BigDecimal("80.00"));
        verify(cuentaFondoService, never()).acreditar(any(), any());
        verify(asientoContableService).registrarDesdeOrigen(sesion, cajero);
    }

    @Test
    @DisplayName("cerrarSesion: rechaza cerrar una sesión que ya estaba cerrada")
    void cerrarSesion_yaCerrada_lanzaIllegalState() {
        SesionCaja sesion = crearSesionAbierta(23L);
        sesion.cerrar(cajero, new BigDecimal("1000.00"), new BigDecimal("1000.00"));

        when(sesionCajaRepository.findByIdForUpdate(23L)).thenReturn(Optional.of(sesion));
        when(cuentaFondoService.obtenerYBloquearActivo(10L)).thenReturn(fondoCaja);

        assertThrows(IllegalStateException.class, () ->
                sesionCajaService.cerrarSesion(23L, new CerrarSesionCajaRequest(new BigDecimal("1000.00")), cajero)
        );
        verify(sesionCajaRepository, never()).save(any());
    }

    @Test
    @DisplayName("buscarDetalleAdmin: expone efectivoEsperado y diferencia de arqueo")
    void buscarDetalleAdmin_sesionCerrada_calculaDiferencia() {
        SesionCaja sesion = crearSesionAbierta(24L);
        sesion.cerrar(cajero, new BigDecimal("1000.00"), new BigDecimal("950.00"));
        when(sesionCajaRepository.findById(24L)).thenReturn(Optional.of(sesion));

        SesionCajaAdminResponse detalle = sesionCajaService.buscarDetalleAdmin(24L);

        assertEquals(0, new BigDecimal("1000.00").compareTo(detalle.efectivoEsperado()));
        assertEquals(0, new BigDecimal("950.00").compareTo(detalle.efectivoDeclarado()));
        assertEquals(0, new BigDecimal("-50.00").compareTo(detalle.diferencia()));
        assertEquals("Cajero Turno Mañana", detalle.usuarioCierre());
    }

    @Test
    @DisplayName("buscarSesionActivaPorUsuario: lanza EntityNotFoundException si no hay turno abierto")
    void buscarSesionActivaPorUsuario_sinTurno_lanzaNotFound() {
        when(sesionCajaRepository.findSesionAbiertaPorUsuario(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
                sesionCajaService.buscarSesionActivaPorUsuario(cajero)
        );
    }

    @Test
    @DisplayName("exigirSesionAbierta: lanza 409 si la sesión ya está cerrada")
    void exigirSesionAbierta_cerrada_lanzaConflict() {
        SesionCaja sesion = crearSesionAbierta(25L);
        sesion.cerrar(cajero, new BigDecimal("1000.00"), new BigDecimal("1000.00"));
        when(sesionCajaRepository.findByIdForShare(25L)).thenReturn(Optional.of(sesion));

        BusinessException ex = assertThrows(BusinessException.class, () ->
                sesionCajaService.exigirSesionAbierta(25L)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("listarHistorialAdmin: filtra con zona horaria del local y rechaza rango invertido")
    void listarHistorialAdmin_filtrosYRangoInvalido() {
        LocalDate d1 = LocalDate.of(2026, 12, 1);
        LocalDate d2 = LocalDate.of(2026, 12, 22);
        assertEquals(
                HttpStatus.UNPROCESSABLE_CONTENT,
                assertThrows(BusinessException.class, () -> sesionCajaService.listarHistorialAdmin(null, null, d2, d1)).getStatus()
        );

        SesionCaja cerrada = crearSesionAbierta(30L);
        cerrada.cerrar(cajero, new BigDecimal("1000.00"), new BigDecimal("980.00"));
        when(configuracionLocalService.obtenerZonaHoraria()).thenReturn(ZoneId.of("America/Argentina/Buenos_Aires"));
        when(sesionCajaRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(cerrada));

        List<SesionCajaAdminResponse> lista = sesionCajaService.listarHistorialAdmin(5L, EstadoCaja.CERRADA, d1, d2);
        assertEquals(1, lista.size());
        assertEquals(0, new BigDecimal("-20.00").compareTo(lista.getFirst().diferencia()));
    }

    private SesionCaja crearSesionAbierta(Long id) {
        return SesionCaja.builder()
                .id(id)
                .caja(caja)
                .usuarioApertura(cajero)
                .montoInicial(new BigDecimal("1000.00"))
                .estado(EstadoCaja.ABIERTA)
                .build();
    }
}