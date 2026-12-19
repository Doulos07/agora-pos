package com.doulos.agora_pos.contabilidad.domain;

import java.util.List;

public interface ReconciliadorCache {
    TipoCacheReconciliacion tipo();
    List<DiscrepanciaCache> verificar();
}