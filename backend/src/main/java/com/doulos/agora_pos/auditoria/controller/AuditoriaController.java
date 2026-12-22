package com.doulos.agora_pos.auditoria.controller;

import com.doulos.agora_pos.auditoria.dto.AuditoriaEventoResponse;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaConsultaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('auditoria:ver')")
public class AuditoriaController {

    private final AuditoriaConsultaService consultaService;

    @GetMapping
    public ResponseEntity<Page<AuditoriaEventoResponse>> buscar(
            @RequestParam(required = false) EntidadAuditada entidad,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) AccionAuditoria accion,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @PageableDefault(size = 50, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(
                consultaService.buscar(entidad, entidadId, accion, usuarioId, desde, hasta, pageable)
        );
    }
}