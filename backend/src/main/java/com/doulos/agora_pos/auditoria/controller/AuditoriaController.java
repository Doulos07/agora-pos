package com.doulos.agora_pos.auditoria.controller;

import com.doulos.agora_pos.auditoria.dto.AuditoriaEventoResponse;
import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaConsultaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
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
@Tag(name = "Auditoría")
public class AuditoriaController {

    private final AuditoriaConsultaService consultaService;

    @Operation(
            summary = "Buscar eventos de auditoría",
            description = "Consulta paginada e inmutable de eventos auditados. Requiere `auditoria:ver`. Las fechas `desde`/`hasta` usan `LocalDate` (`YYYY-MM-DD`)."
    )
    @ApiResponse(responseCode = "200", description = "Página de eventos de auditoría")
    @GetMapping
    public ResponseEntity<Page<AuditoriaEventoResponse>> buscar(
            @Parameter(description = "Tipo de entidad auditada") @RequestParam(required = false) EntidadAuditada entidad,
            @Parameter(description = "ID de la entidad auditada") @RequestParam(required = false) Long entidadId,
            @Parameter(description = "Acción realizada") @RequestParam(required = false) AccionAuditoria accion,
            @Parameter(description = "ID del usuario que ejecutó la acción") @RequestParam(required = false) Long usuarioId,
            @Parameter(description = "Fecha inicial inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusive (YYYY-MM-DD)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @ParameterObject @PageableDefault(size = 50, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(
                consultaService.buscar(entidad, entidadId, accion, usuarioId, desde, hasta, pageable)
        );
    }
}