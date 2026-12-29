package com.doulos.agora_pos.configuracion.controller;

import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalActualizarRequest;
import com.doulos.agora_pos.configuracion.dto.ConfiguracionLocalResponse;
import com.doulos.agora_pos.configuracion.service.ConfiguracionLocalService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracion")
@RequiredArgsConstructor
@Tag(name = "Configuración local")
public class ConfiguracionLocalController {

    private final ConfiguracionLocalService configuracionLocalService;

    @Operation(summary = "Obtener configuración local", description = "Disponible para cualquier usuario autenticado.")
    @ApiResponse(responseCode = "200", description = "Configuración vigente del comercio")
    @GetMapping
    public ResponseEntity<ConfiguracionLocalResponse> configuracionLocal (){
         return ResponseEntity.ok(configuracionLocalService.obtenerConfiguracion());
    }

    @Operation(summary = "Actualizar configuración local", description = "Requiere permiso `configuracion:gestionar`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Configuración actualizada"),
            @ApiResponse(responseCode = "400", description = "Error de validación", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping
    @PreAuthorize("hasAuthority('configuracion:gestionar')")
    public ResponseEntity<ConfiguracionLocalResponse> edit (
            @Valid @RequestBody ConfiguracionLocalActualizarRequest config) {

        return ResponseEntity.ok(configuracionLocalService.actualizarConfiguracion(config));

    }
}
