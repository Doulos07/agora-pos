package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.AuthResponse;
import com.doulos.agora_pos.auth.dto.LoginRequest;
import com.doulos.agora_pos.auth.dto.RefreshTokenRequest;
import com.doulos.agora_pos.auth.dto.UsuarioActualResponse;
import com.doulos.agora_pos.auth.entity.Permiso;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Controlador REST encargado de los endpoints públicos de autenticación y
 * consulta del perfil de sesión activa en Ágora POS.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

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
    @GetMapping("/me")
    public ResponseEntity<UsuarioActualResponse> me(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(authService.obtenerPerfilActual(usuario));
    }

    private String extraerIpCliente(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}