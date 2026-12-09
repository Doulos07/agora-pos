package com.doulos.agora_pos.auth.controller;

import com.doulos.agora_pos.auth.dto.AuthResponse;
import com.doulos.agora_pos.auth.dto.LoginRequest;
import com.doulos.agora_pos.auth.dto.RefreshTokenRequest;
import com.doulos.agora_pos.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST que expone los endpoints de autenticación y gestión de sesiones.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Inicia sesión con credenciales de usuario y devuelve Access Token y Refresh Token.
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
     * Renueva el par de tokens rotando el Refresh Token activo.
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
     * Revoca el Refresh Token activo para cerrar la sesión del cliente.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    private String extraerIpCliente(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}