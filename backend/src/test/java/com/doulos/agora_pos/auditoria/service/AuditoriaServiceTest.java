package com.doulos.agora_pos.auditoria.service;

import com.doulos.agora_pos.auditoria.entity.AuditoriaEvento;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.repository.AuditoriaEventoRepository;
import com.doulos.agora_pos.auth.entity.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock private AuditoriaEventoRepository repository;
    @InjectMocks private AuditoriaService service;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Captura usuario desde SecurityContext y guarda snapshot antes/después")
    void registrar_conUsuarioAutenticado_guardaEvento() {
        Usuario admin = Usuario.builder().id(7L).email("admin@agora.local").nombreCompleto("Admin").activo(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, List.of())
        );

        Map<String, Object> antes = AuditoriaService.snapshot("limiteCredito", new BigDecimal("20000.00"), "telefono", null);
        Map<String, Object> despues = AuditoriaService.snapshot("limiteCredito", new BigDecimal("50000.00"), "telefono", "221555");

        service.registrar(EntidadAuditada.CLIENTE, 15L, AccionAuditoria.ACTUALIZAR, antes, despues);

        ArgumentCaptor<AuditoriaEvento> captor = ArgumentCaptor.forClass(AuditoriaEvento.class);
        verify(repository).save(captor.capture());

        AuditoriaEvento ev = captor.getValue();
        assertEquals(EntidadAuditada.CLIENTE, ev.getEntidad());
        assertEquals(15L, ev.getEntidadId());
        assertEquals(7L, ev.getUsuarioId());
        assertEquals("admin@agora.local", ev.getUsuarioEmail());
        assertEquals(new BigDecimal("20000.00"), ev.getDatosAnteriores().get("limiteCredito"));
        assertEquals(new BigDecimal("50000.00"), ev.getDatosNuevos().get("limiteCredito"));
    }

    @Test
    @DisplayName("Omite registro si ACTUALIZAR no produce cambios en los campos auditados")
    void registrar_actualizarSinCambios_noGuarda() {
        Map<String, Object> igual = AuditoriaService.snapshot("activo", true, "cuit", null);

        service.registrar(EntidadAuditada.PROVEEDOR, 3L, AccionAuditoria.ACTUALIZAR, igual, Map.copyOf(Map.of("activo", true)));
        verify(repository, times(1)).save(any());

        reset(repository);
        service.registrar(EntidadAuditada.PROVEEDOR, 3L, AccionAuditoria.ACTUALIZAR, igual, AuditoriaService.snapshot("activo", true, "cuit", null));
        verifyNoInteractions(repository);
    }
}