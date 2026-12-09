package com.doulos.agora_pos.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Manejador de acceso denegado en la cadena de filtros de Spring Security.
 * <p>
 * Responde con {@code 403 Forbidden} en formato JSON cuando un usuario que ya posee
 * un JWT válido intenta acceder a una ruta restringida por reglas HTTP sin contar
 * con los roles o permisos necesarios.
 * </p>
 */
@Component
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    /**
     * Escribe la respuesta HTTP {@code 403 Forbidden} en JSON al denegar el acceso.
     *
     * @param request               petición HTTP rechazada
     * @param response              respuesta HTTP donde se escribe el JSON
     * @param accessDeniedException excepción de autorización lanzada por Spring Security
     * @throws IOException si falla la escritura en el stream de salida
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        JwtAuthenticationEntryPoint.escribirJsonError(
                response,
                HttpStatus.FORBIDDEN,
                "Acceso denegado: permisos insuficientes",
                request.getRequestURI()
        );
    }
}