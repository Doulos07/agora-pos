package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.domain.PartidaContable;
import com.doulos.agora_pos.contabilidad.domain.TipoOrigenAsiento;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.CrearLineaAsientoRequest;
import com.doulos.agora_pos.contabilidad.entity.AsientoContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.repository.AsientoContableRepository;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AsientoContableServiceTest {

    @Mock private CuentaAutomaticaService cuentaAutomaticaService;
    @Mock private CuentaContableService cuentaContableService;
    @Mock private CuentaFondoService cuentaFondoService;
    @Mock private AsientoContableRepository asientoRepository;

    @InjectMocks
    private AsientoContableService service;

    private Usuario usuario;
    private CuentaContable cuentaCaja;
    private CuentaContable cuentaCapital;

    @BeforeEach
    void setUp() {
        usuario = Usuario.builder().id(1L).nombreCompleto("Contador").email("cont@agora.local").activo(true).build();
        cuentaCaja = CuentaContable.builder()
                .id(10L).codigo("1.1.01").nombre("Caja").tipo(TipoCuentaContable.ACTIVO).imputable(true).activo(true).build();
        cuentaCapital = CuentaContable.builder()
                .id(20L).codigo("3.1.01").nombre("Capital").tipo(TipoCuentaContable.PATRIMONIO_NETO).imputable(true).activo(true).build();
    }

    @Test
    @DisplayName("crearAsientoManual: balanceado guarda asiento e impacta fondos vinculados")
    void crearManual_balanceado_guardaEImpactaFondos() {
        when(cuentaAutomaticaService.obtenerIdsCuentasDeSubmayor(any())).thenReturn(Set.of(99L));
        when(cuentaContableService.obtenerEntidadActivaEImputable(10L)).thenReturn(cuentaCaja);
        when(cuentaContableService.obtenerEntidadActivaEImputable(20L)).thenReturn(cuentaCapital);
        when(asientoRepository.save(any(AsientoContable.class))).thenAnswer(inv -> inv.getArgument(0));

        CrearAsientoContableRequest dto = new CrearAsientoContableRequest(
                "Aporte manual",
                List.of(
                        new CrearLineaAsientoRequest(10L, new BigDecimal("500.00"), BigDecimal.ZERO),
                        new CrearLineaAsientoRequest(20L, BigDecimal.ZERO, new BigDecimal("500.00"))
                )
        );

        AsientoContableDetailResponse res = service.crearAsientoManual(dto, usuario);

        assertEquals("Aporte manual", res.descripcion());
        assertEquals(2, res.lineas().size());
        verify(cuentaFondoService).impactarSiSonFondos(Map.of(
                10L, new BigDecimal("500.00"),
                20L, new BigDecimal("-500.00")
        ));
        verify(asientoRepository).save(any(AsientoContable.class));
    }

    @Test
    @DisplayName("crearAsientoManual: bloquea imputación directa sobre cuentas de submayor")
    void crearManual_cuentaDeSubmayor_lanzaIllegalState() {
        when(cuentaAutomaticaService.obtenerIdsCuentasDeSubmayor(any())).thenReturn(Set.of(10L));
        when(cuentaContableService.obtenerEntidadActivaEImputable(10L)).thenReturn(cuentaCaja);

        CrearAsientoContableRequest dto = new CrearAsientoContableRequest(
                "Ajuste prohibido",
                List.of(
                        new CrearLineaAsientoRequest(10L, new BigDecimal("100.00"), BigDecimal.ZERO),
                        new CrearLineaAsientoRequest(20L, BigDecimal.ZERO, new BigDecimal("100.00"))
                )
        );

        assertThrows(IllegalStateException.class, () -> service.crearAsientoManual(dto, usuario));
        verify(asientoRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-CON-04: rechaza asiento desbalanceado o línea con debe y haber a la vez")
    void crearManual_desbalanceadoOAmbosLados_lanzaIllegalArgument() {
        when(cuentaAutomaticaService.obtenerIdsCuentasDeSubmayor(any())).thenReturn(Set.of());
        when(cuentaContableService.obtenerEntidadActivaEImputable(10L)).thenReturn(cuentaCaja);
        when(cuentaContableService.obtenerEntidadActivaEImputable(20L)).thenReturn(cuentaCapital);

        CrearAsientoContableRequest desbalanceado = new CrearAsientoContableRequest(
                "Mal balance",
                List.of(
                        new CrearLineaAsientoRequest(10L, new BigDecimal("500.00"), BigDecimal.ZERO),
                        new CrearLineaAsientoRequest(20L, BigDecimal.ZERO, new BigDecimal("499.99"))
                )
        );
        assertThrows(IllegalArgumentException.class, () -> service.crearAsientoManual(desbalanceado, usuario));

        CrearAsientoContableRequest ambosLados = new CrearAsientoContableRequest(
                "Doble columna",
                List.of(
                        new CrearLineaAsientoRequest(10L, new BigDecimal("100.00"), new BigDecimal("100.00")),
                        new CrearLineaAsientoRequest(20L, BigDecimal.ZERO, new BigDecimal("100.00"))
                )
        );
        assertThrows(IllegalArgumentException.class, () -> service.crearAsientoManual(ambosLados, usuario));
        verify(asientoRepository, never()).save(any());

        verifyNoInteractions(cuentaFondoService);

    }

    @Test
    @DisplayName("RN-CON-06: revertirPorOrigen invierte debe/haber y bloquea doble reversa")
    void revertirPorOrigen_inviertePartidasYBloqueaReversaDuplicada() {
        AsientoContable original = AsientoContable.crear(
                "Compra #7", usuario, TipoOrigenAsiento.COMPRA, 7L,
                List.of(
                        PartidaContable.debe(cuentaCaja, new BigDecimal("1200.00")),
                        PartidaContable.haber(cuentaCapital, new BigDecimal("1200.00"))
                )
        );
        ReflectionTestUtils.setField(original, "id", 50L);

        when(asientoRepository.findByCompraId(7L)).thenReturn(Optional.of(original));
        when(asientoRepository.existsByReversaAsientoId(50L)).thenReturn(false);
        when(asientoRepository.save(any(AsientoContable.class))).thenAnswer(inv -> inv.getArgument(0));

        AsientoContable reversa = service.revertirPorOrigen(TipoOrigenAsiento.COMPRA, 7L, usuario, "Error de carga");

        assertEquals(original, reversa.getReversaAsiento());
        assertEquals(new BigDecimal("1200.00"), reversa.getLineas().get(0).getHaber());
        assertEquals(new BigDecimal("1200.00"), reversa.getLineas().get(1).getDebe());
        assertThrows(IllegalStateException.class, () -> reversa.crearReversa(usuario, "Re-reversa"));

        when(asientoRepository.existsByReversaAsientoId(50L)).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () ->
                service.revertirPorOrigen(TipoOrigenAsiento.COMPRA, 7L, usuario, "Duplicada")
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    @DisplayName("crearReversa: rechaza motivo vacío o nulo con IllegalArgumentException")
    void crearReversa_motivoBlanco_lanzaIllegalArgument() {
        AsientoContable original = AsientoContable.crear(
                "Asiento base", usuario, TipoOrigenAsiento.MANUAL, null,
                List.of(
                        PartidaContable.debe(cuentaCaja, new BigDecimal("100.00")),
                        PartidaContable.haber(cuentaCapital, new BigDecimal("100.00"))
                )
        );
        assertThrows(IllegalArgumentException.class, () -> original.crearReversa(usuario, "   "));
        assertThrows(IllegalArgumentException.class, () -> original.crearReversa(usuario, null));
    }
}