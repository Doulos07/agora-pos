package com.doulos.agora_pos.contabilidad.controller;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contabilidad/asientos")
@RequiredArgsConstructor
@Tag(name = "Asientos contables")
public class AsientoContableController {

    private final AsientoContableService asientoContableService;

    @Operation(
            summary = "Crear asiento contable manual",
            description = "Solo dispone de `POST` (los asientos son inmutables). Debe estar balanceado (Debe = Haber). Requiere `contabilidad:gestionar`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Asiento creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cuenta contable no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Asiento desbalanceado o cuenta no imputable", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAuthority('contabilidad:gestionar')")
    public ResponseEntity<AsientoContableDetailResponse> crearManual(
            @Valid @RequestBody CrearAsientoContableRequest dto,
            @AuthenticationPrincipal Usuario usuario
    ) {
        AsientoContableDetailResponse creado = asientoContableService.crearAsientoManual(dto, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}