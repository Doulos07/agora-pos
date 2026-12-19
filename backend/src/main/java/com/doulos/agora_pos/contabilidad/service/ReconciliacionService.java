package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.contabilidad.domain.DiscrepanciaCache;
import com.doulos.agora_pos.contabilidad.domain.ReconciliadorCache;
import com.doulos.agora_pos.contabilidad.dto.reconciliacion.ReporteReconciliacionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReconciliacionService {

    private final List<ReconciliadorCache> reconciliadores;
    private final AtomicReference<ReporteReconciliacionResponse> ultimoReporte = new AtomicReference<>();

    // Proceso diario RN-CON-10 en solo lectura (nunca autocorrige)
    @Scheduled(
            cron = "${app.reconciliacion.cron:0 0 3 * * *}",
            zone = "${app.reconciliacion.zone:America/Argentina/Buenos_Aires}"
    )
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public void ejecutarDiaria() {
        correrVerificacion();
    }

    // Ejecución manual desde el panel de SUPERADMIN
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReporteReconciliacionResponse ejecutarAhora() {
        return correrVerificacion();
    }

    public Optional<ReporteReconciliacionResponse> obtenerUltimoReporte() {
        return Optional.ofNullable(ultimoReporte.get());
    }

    private ReporteReconciliacionResponse correrVerificacion() {
        List<DiscrepanciaCache> discrepancias = new ArrayList<>();
        for (ReconciliadorCache reconciliador : reconciliadores) {
            discrepancias.addAll(reconciliador.verificar());
        }

        ReporteReconciliacionResponse reporte = ReporteReconciliacionResponse.de(
                OffsetDateTime.now(ZoneOffset.UTC),
                discrepancias
        );
        ultimoReporte.set(reporte);

        if (reporte.consistente()) {
            log.info("Reconciliación de cachés OK ({} verificadores)", reconciliadores.size());
        } else {
            log.error("ALERTA SUPERADMIN - {} discrepancias en cachés: {}",
                    reporte.totalDiscrepancias(), discrepancias);
        }
        return reporte;
    }
}