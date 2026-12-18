package com.doulos.agora_pos.contabilidad.domain;

import java.util.List;

public interface Contabilizable {
    TipoOrigenAsiento tipoOrigen();
    Long origenId();
    String descripcionAsiento();
    List<PartidaContable> generarPartidas(ResolutorCuentas resolutor);
}