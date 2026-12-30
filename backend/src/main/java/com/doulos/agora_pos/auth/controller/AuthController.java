package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.auth.AuthResponse;
import com.doulos.agora_pos.auth.dto.auth.LoginPinRequest;
import com.doulos.agora_pos.auth.dto.auth.LoginRequest;
import com.doulos.agora_pos.auth.dto.auth.OperadorPinResponse;
import com.doulos.agora_pos.auth.dto.auth.RefreshTokenRequest;
import com.doulos.agora_pos.auth.dto.auth.UsuarioActualResponse;
import com.doulos.agora_pos.auth.dto.usuario.EstablecerPinRequest;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.AuthService;
import com.doulos.agora_pos.auth.service.UsuarioService;
import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST encargado de los endpoints públicos de autenticación y
 * consulta del perfil de sesión activa en Ágora POS.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    /**
     * Autentica al usuario con email y contraseña e inicia una sesión persistente.
     * <p>
     * Responde {@code 200 OK} con el par de tokens, {@code 400 Bad Request} si el JSON
     * no cumple las validaciones, o {@code 401 Unauthorized} si las credenciales son inválidas.
     * </p>
     *
     * @param request     credenciales enviadas por el cliente
     * @param httpRequest petición HTTP para extraer {@code User-Agent} e IP de auditoría
     * @return tokens de acceso/renovación y datos básicos del usuario
     */
    @Operation(
            summary = "Iniciar sesión",
            description = "Autentica al usuario con email y contraseña y emite un par Access Token + Refresh Token."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticación exitosa"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas o usuario inactivo", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        String userAgent = httpRequest.getHeader("User-Agent");
        String ip = extraerIpCliente(httpRequest);
        return ResponseEntity.ok(authService.authenticate(request, userAgent, ip));
    }

    /**
     * Emite un nuevo par Access Token + Refresh Token rotando el Refresh Token actual.
     * <p>
     * Responde {@code 200 OK} si la renovación es válida, o {@code 401 Unauthorized}
     * si el token ya fue utilizado, revocado o superó los 7 días de expiración absoluta.
     * </p>
     *
     * @param request     solicitud con el Refresh Token crudo vigente
     * @param httpRequest petición HTTP para registrar {@code User-Agent} e IP en la nueva sesión
     * @return nuevo par de tokens
     */
    @Operation(
            summary = "Renovar tokens",
            description = "Emite un nuevo par Access Token + Refresh Token rotando el Refresh Token actual. Si detecta reutilización, revoca las sesiones asociadas."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens renovados"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh token inválido, reutilizado, revocado o expirado", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest
    ) {
        String userAgent = httpRequest.getHeader("User-Agent");
        String ip = extraerIpCliente(httpRequest);
        return ResponseEntity.ok(authService.refresh(request, userAgent, ip));
    }

    /**
     * Revoca en base de datos el Refresh Token asociado a la sesión actual.
     * <p>
     * Responde {@code 204 No Content} de forma idempotente incluso si el token ya estaba cerrado.
     * </p>
     *
     * @param request solicitud con el Refresh Token a invalidar
     * @return respuesta vacía con estado {@code 204}
     */
    @Operation(
            summary = "Cerrar sesión",
            description = "Revoca en base de datos el Refresh Token actual de forma idempotente."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sesión revocada (o ya estaba cerrada)"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Devuelve la identidad, roles y permisos efectivos del usuario autenticado.
     *
     * @param usuario entidad {@link Usuario} inyectada desde el contexto de seguridad
     * @return perfil actualizado y permisos vigentes en {@code 200 OK}
     */
    @Operation(
            summary = "Obtener perfil actual",
            description = "Devuelve identidad, roles (sin prefijo ROLE_) y permisos efectivos del usuario autenticado."
    )
    @ApiResponse(responseCode = "200", description = "Perfil actual del usuario")
    @GetMapping("/me")
    public ResponseEntity<UsuarioActualResponse> me(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(authService.obtenerPerfilActual(usuario));
    }

    @Operation(
            summary = "Listar operadores con PIN habilitado",
            description = "Disponible solo para sesiones autenticadas en mostrador (`cajas:operar` o `ventas:crear`). No expone emails ni roles."
    )
    @ApiResponse(responseCode = "200", description = "Operadores con PIN configurado")
    @GetMapping("/operadores-pin")
    @PreAuthorize("hasAnyAuthority('cajas:operar', 'ventas:crear')")
    public ResponseEntity<List<OperadorPinResponse>> listarOperadoresPin() {
        return ResponseEntity.ok(authService.listarOperadoresPin());
    }

    @Operation(
            summary = "Cambiar usuario en terminal compartida con PIN",
            description = "Requiere una sesión autenticada activa en la computadora del local. Revoca el refresh token anterior y emite tokens del nuevo operador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cambio de usuario exitoso"),
            @ApiResponse(responseCode = "401", description = "PIN inválido o usuario inactivo", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "429", description = "Demasiados intentos fallidos", content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/login-pin")
    public ResponseEntity<AuthResponse> loginPin(
            @Valid @RequestBody LoginPinRequest request,
            HttpServletRequest httpRequest
    ) {
        String userAgent = httpRequest.getHeader("User-Agent");
        String ip = extraerIpCliente(httpRequest);
        return ResponseEntity.ok(authService.autenticarConPin(request, userAgent, ip));
    }

    @Operation(summary = "Configurar o eliminar mi propio PIN", description = "Permite al usuario autenticado definir o limpiar su PIN (4-6 dígitos).")
    @ApiResponse(responseCode = "204", description = "PIN actualizado")
    @PutMapping("/mi-pin")
    public ResponseEntity<Void> actualizarMiPin(
            @AuthenticationPrincipal Usuario usuario,
            @Valid @RequestBody EstablecerPinRequest request
    ) {
        usuarioService.establecerPin(usuario.getId(), request);
        return ResponseEntity.noContent().build();
    }

    private String extraerIpCliente(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String candidate = (forwardedFor != null && !forwardedFor.isBlank())
                ? forwardedFor.split(",")[0].trim()
                : request.getRemoteAddr();
        if (candidate != null && candidate.length() <= 45) {
            return candidate;
        }
        String fallback = request.getRemoteAddr();
        if (fallback == null) {
            return null;
        }
        return fallback.length() <= 45 ? fallback : fallback.substring(0, 45);
    }
}