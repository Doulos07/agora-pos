package com.doulos.agora_pos.caja.controller;


import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.dto.sesionCaja.CerrarSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.CrearSesionCajaRequest;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaAdminResponse;
import com.doulos.agora_pos.caja.dto.sesionCaja.SesionCajaOperativaResponse;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/sesiones-caja")
@RequiredArgsConstructor
public class SesionCajaController {

    private final SesionCajaService sesionCajaService;

    // Endpoints operativos (Cajero): devuelven vista sin efectivoEsperado
    @PostMapping("/abrir")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> abrir(
            @Valid @RequestBody CrearSesionCajaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sesionCajaService.abrirSesion(dto, usuario));
    }

    @PostMapping("/{sesionId}/cerrar")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> cerrar(
            @PathVariable Long sesionId,
            @Valid @RequestBody CerrarSesionCajaRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(sesionCajaService.cerrarSesion(sesionId, dto, usuario));
    }


    @GetMapping("/activa")
    @PreAuthorize("hasAuthority('cajas:operar')")
    public ResponseEntity<SesionCajaOperativaResponse> obtenerMiSesionActiva(
            @AuthenticationPrincipal Usuario usuario
    ) {
        return ResponseEntity.ok(sesionCajaService.buscarSesionActivaPorUsuario(usuario));
    }

    /*
    // Endpoints de auditoría (Admin / Supervisor): devuelven arqueo completo
    @GetMapping
    //@PreAuthorize("hasAuthority('cajas:auditar')")
    public ResponseEntity<List<SesionCajaAdminResponse>> listarHistorial() {
        return ResponseEntity.ok(sesionCajaService.listarHistorialAdmin());
    }
    */

    @GetMapping("/{sesionId}")
    @PreAuthorize("hasAuthority('cajas:auditar')")
    public ResponseEntity<SesionCajaAdminResponse> buscarDetalle(@PathVariable Long sesionId) {
        return ResponseEntity.ok(sesionCajaService.buscarDetalleAdmin(sesionId));
    }

}
