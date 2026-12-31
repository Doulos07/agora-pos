package com.doulos.agora_pos.caja;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrenciaIdempotenciaIntegrationTest {

    @Autowired private MovimientoFondoService movimientoFondoService;
    @Autowired private SesionCajaService sesionCajaService;
    @Autowired private CajaService cajaService;
    @Autowired private CuentaContableService cuentaContableService;
    @Autowired private CuentaFondoService cuentaFondoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcClient jdbcClient;
    @Autowired private TransactionTemplate transactionTemplate;

    private final List<Long> createdCuentaFondoIds = new ArrayList<>();
    private final List<Long> createdCuentaContableIds = new ArrayList<>();
    private final List<Long> createdCajaIds = new ArrayList<>();
    private final List<Long> createdSesionIds = new ArrayList<>();
    private final List<UUID> createdIdempotencyKeys = new ArrayList<>();

    @AfterEach
    void limpiarDatosCreados() {
        transactionTemplate.executeWithoutResult(status -> {
            jdbcClient.sql("ALTER TABLE public.movimientos_fondo DISABLE TRIGGER trg_movimientos_fondo_inmutable").update();
            jdbcClient.sql("ALTER TABLE public.lineas_asiento DISABLE TRIGGER trg_lineas_asiento_inmutable").update();
            jdbcClient.sql("ALTER TABLE public.asientos_contables DISABLE TRIGGER trg_asientos_contables_inmutable").update();
            try {
                for (UUID key : createdIdempotencyKeys) {
                    List<Long> asientoIds = jdbcClient.sql("""
                                    SELECT id FROM public.asientos_contables
                                    WHERE movimiento_fondo_id IN (
                                        SELECT id FROM public.movimientos_fondo WHERE idempotency_key = :key
                                    )
                                    """)
                            .param("key", key)
                            .query(Long.class)
                            .list();
                    for (Long asientoId : asientoIds) {
                        jdbcClient.sql("DELETE FROM public.lineas_asiento WHERE asiento_id = :id")
                                .param("id", asientoId).update();
                        jdbcClient.sql("DELETE FROM public.asientos_contables WHERE id = :id")
                                .param("id", asientoId).update();
                    }
                    jdbcClient.sql("DELETE FROM public.movimientos_fondo WHERE idempotency_key = :key")
                            .param("key", key).update();
                }

                for (Long sesionId : createdSesionIds) {
                    jdbcClient.sql("DELETE FROM public.sesiones_caja WHERE id = :id")
                            .param("id", sesionId).update();
                }
                for (Long cajaId : createdCajaIds) {
                    jdbcClient.sql("DELETE FROM public.sesiones_caja WHERE caja_id = :id")
                            .param("id", cajaId).update();
                    jdbcClient.sql("DELETE FROM public.cajas WHERE id = :id")
                            .param("id", cajaId).update();
                }
                for (Long fondoId : createdCuentaFondoIds) {
                    jdbcClient.sql("DELETE FROM public.cuentas_fondo WHERE id = :id")
                            .param("id", fondoId).update();
                }
                for (Long ccId : createdCuentaContableIds) {
                    jdbcClient.sql("DELETE FROM public.cuentas_contables WHERE id = :id")
                            .param("id", ccId).update();
                }
            } finally {
                jdbcClient.sql("ALTER TABLE public.asientos_contables ENABLE TRIGGER trg_asientos_contables_inmutable").update();
                jdbcClient.sql("ALTER TABLE public.lineas_asiento ENABLE TRIGGER trg_lineas_asiento_inmutable").update();
                jdbcClient.sql("ALTER TABLE public.movimientos_fondo ENABLE TRIGGER trg_movimientos_fondo_inmutable").update();
            }
        });

        createdIdempotencyKeys.clear();
        createdSesionIds.clear();
        createdCajaIds.clear();
        createdCuentaFondoIds.clear();
        createdCuentaContableIds.clear();
    }

    @Test
    @DisplayName("Concurrencia RN-SEG-07: dos aportes simultáneos con la misma idempotencyKey persisten un solo movimiento")
    void movimientoFondo_conMismaIdempotencyKeyConcurrente_creaSoloUno() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local")
                .orElseThrow();

        Long ccActivoId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.98." + suffix, "Caja Conc " + suffix, TipoCuentaContable.ACTIVO, true
        )).id();
        createdCuentaContableIds.add(ccActivoId);

        Long ccCapitalId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "3.98." + suffix, "Capital Conc " + suffix, TipoCuentaContable.PATRIMONIO_NETO, true
        )).id();
        createdCuentaContableIds.add(ccCapitalId);

        Long fondoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                ccActivoId, "Fondo Conc " + suffix, TipoCuentaFondo.EFECTIVO
        )).id();
        createdCuentaFondoIds.add(fondoId);

        UUID idempotencyKey = UUID.randomUUID();
        createdIdempotencyKeys.add(idempotencyKey);

        MovimientoFondoRequest req = new MovimientoFondoRequest(
                idempotencyKey,
                TipoMovimientoFondo.APORTE,
                null,
                fondoId,
                ccCapitalId,
                new BigDecimal("1000.00"),
                "Aporte concurrente test " + suffix
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<MovimientoFondoResponse> f1 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return movimientoFondoService.registrarMovimiento(req, admin);
            });
            Future<MovimientoFondoResponse> f2 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return movimientoFondoService.registrarMovimiento(req, admin);
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            MovimientoFondoResponse r1 = f1.get(15, TimeUnit.SECONDS);
            MovimientoFondoResponse r2 = f2.get(15, TimeUnit.SECONDS);
            assertEquals(r1.id(), r2.id(), "Ambos reintentos concurrentes deben devolver el mismo movimiento");
        } finally {
            pool.shutdownNow();
        }

        Long countMovs = jdbcClient.sql("SELECT COUNT(*) FROM public.movimientos_fondo WHERE idempotency_key = :key")
                .param("key", idempotencyKey)
                .query(Long.class).single();
        assertEquals(1L, countMovs);

        BigDecimal saldoFondo = jdbcClient.sql("SELECT saldo_actual FROM public.cuentas_fondo WHERE id = :id")
                .param("id", fondoId)
                .query(BigDecimal.class).single();
        assertEquals(0, new BigDecimal("1000.00").compareTo(saldoFondo));
    }

    @Test
    @DisplayName("Concurrencia sesiones de caja: dos aperturas simultáneas sobre la misma caja permiten solo una")
    void abrirSesionCaja_concurrenteSobreMismaCaja_permiteSoloUna() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos("admin@agora.local")
                .orElseThrow();

        Long ccActivoId = cuentaContableService.crearCuentaContable(new CuentaContableRequest(
                null, "1.1.97." + suffix, "Caja Open Conc " + suffix, TipoCuentaContable.ACTIVO, true
        )).id();
        createdCuentaContableIds.add(ccActivoId);

        Long fondoId = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(
                ccActivoId, "Fondo Open Conc " + suffix, TipoCuentaFondo.EFECTIVO
        )).id();
        createdCuentaFondoIds.add(fondoId);

        Long cajaId = cajaService.crearCaja(new CrearCajaRequest(
                "Caja Conc " + suffix, "Test", fondoId
        )).id();
        createdCajaIds.add(cajaId);

        CrearSesionCajaRequest req = new CrearSesionCajaRequest(cajaId, BigDecimal.ZERO.setScale(2));
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Throwable> errores = new CopyOnWriteArrayList<>();
        List<SesionCajaOperativaResponse> exitos = new CopyOnWriteArrayList<>();

        try {
            Callable<Void> task = () -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    exitos.add(sesionCajaService.abrirSesion(req, admin));
                } catch (Throwable ex) {
                    errores.add(ex);
                }
                return null;
            };

            Future<Void> f1 = pool.submit(task);
            Future<Void> f2 = pool.submit(task);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            f1.get(15, TimeUnit.SECONDS);
            f2.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        for (SesionCajaOperativaResponse s : exitos) {
            createdSesionIds.add(s.id());
        }

        assertEquals(1, exitos.size(), "Solo una apertura concurrente debe tener éxito");
        assertEquals(1, errores.size(), "La segunda apertura concurrente debe rechazarse");
        Throwable err = errores.getFirst();
        if (err instanceof BusinessException be) {
            assertEquals(HttpStatus.CONFLICT, be.getStatus());
        } else {
            assertInstanceOf(DataIntegrityViolationException.class, err);
        }

        Long sesionesAbiertas = jdbcClient.sql(
                        "SELECT COUNT(*) FROM public.sesiones_caja WHERE caja_id = :cajaId AND estado = 'ABIERTA'")
                .param("cajaId", cajaId)
                .query(Long.class).single();
        assertEquals(1L, sesionesAbiertas);
    }
}
