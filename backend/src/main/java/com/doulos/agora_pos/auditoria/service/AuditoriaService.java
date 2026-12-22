package com.doulos.agora_pos.auditoria.service;

import com.doulos.agora_pos.auditoria.entity.AuditoriaEvento;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.repository.AuditoriaEventoRepository;
import com.doulos.agora_pos.auth.entity.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaEventoRepository repository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void registrar(
            EntidadAuditada entidad,
            Long entidadId,
            AccionAuditoria accion,
            Map<String, Object> datosAnteriores,
            Map<String, Object> datosNuevos
    ) {
        // Evita ruido si una actualización no modificó ningún campo auditado
        if (accion == AccionAuditoria.ACTUALIZAR && Objects.equals(datosAnteriores, datosNuevos)) {
            return;
        }

        Usuario actual = resolverUsuarioActual();
        AuditoriaEvento evento = AuditoriaEvento.builder()
                .entidad(entidad)
                .entidadId(entidadId)
                .accion(accion)
                .usuarioId(actual != null ? actual.getId() : null)
                .usuarioEmail(actual != null ? actual.getEmail() : null)
                .datosAnteriores(datosAnteriores)
                .datosNuevos(datosNuevos)
                .build();

        repository.save(evento);
    }

    // Construye snapshots ordenados admitiendo valores nulos (a diferencia de Map.of)
    public static Map<String, Object> snapshot(Object... paresClaveValor) {
        if (paresClaveValor.length % 2 != 0) {
            throw new IllegalArgumentException("Se requiere una cantidad par de clave/valor");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < paresClaveValor.length; i += 2) {
            map.put(String.valueOf(paresClaveValor[i]), paresClaveValor[i + 1]);
        }
        return map;
    }

    private Usuario resolverUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        return null;
    }
}