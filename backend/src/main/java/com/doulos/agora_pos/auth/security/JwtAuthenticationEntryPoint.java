package com.doulos.agora_pos.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Punto de entrada de autenticación de Spring Security para peticiones no autenticadas.
 * <p>
 * Se ejecuta antes de llegar a los controladores (en la cadena de filtros) y responde
 * con {@code 401 Unauthorized} en formato JSON cuando un endpoint protegido se invoca
 * sin cabecera {@code Authorization: Bearer ...}, con un JWT mal formado o con un JWT vencido.
 * Permite que el frontend detecte el vencimiento del Access Token y dispare {@code /api/auth/refresh}.
 * </p>
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /**
     * Escribe la respuesta HTTP {@code 401 Unauthorized} en JSON cuando falta autenticación válida.
     *
     * @param request       petición HTTP rechazada
     * @param response      respuesta HTTP donde se escribe el JSON
     * @param authException excepción de autenticación detectada por el filtro
     * @throws IOException si falla la escritura en el stream de salida
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        escribirJsonError(
                response,
                HttpStatus.UNAUTHORIZED,
                "Token ausente, inválido o expirado",
                request.getRequestURI()
        );
    }

    /**
     * Serializa una respuesta de error compatible con {@code ApiErrorResponse} directamente
     * sobre el {@link HttpServletResponse} de Servlet.
     *
     * @param response respuesta HTTP del contenedor
     * @param status   estado HTTP a devolver ({@code 401} o {@code 403})
     * @param message  descripción legible del motivo del rechazo
     * @param path     URI de la petición rechazada
     * @throws IOException si ocurre un error de entrada/salida al escribir el cuerpo
     */
    static void escribirJsonError(
            HttpServletResponse response,
            HttpStatus status,
            String message,
            String path
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        String json = """
                {
                  "timestamp": "%s",
                  "status": %d,
                  "error": "%s",
                  "message": "%s",
                  "path": "%s"
                }
                """.formatted(
                OffsetDateTime.now(ZoneOffset.UTC),
                status.value(),
                escapar(status.getReasonPhrase()),
                escapar(message),
                escapar(path)
        );
        response.getWriter().write(json);
    }

    private static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}