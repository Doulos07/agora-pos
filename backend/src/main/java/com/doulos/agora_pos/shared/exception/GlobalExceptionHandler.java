package com.doulos.agora_pos.shared.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;


import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Interceptor centralizado de excepciones para todos los controladores REST de Ágora POS.
 * <p>
 * Evita que Spring Boot redirija errores a {@code /error} (lo que provocaba respuestas
 * vacías o {@code 403}) y convierte cada excepción en un {@link ApiErrorResponse} en JSON.
 * </p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Responde con {@code 401 Unauthorized} cuando falla el proceso de login.
     * <p>
     * Cubre credenciales incorrectas ({@link BadCredentialsException}), cuentas
     * deshabilitadas ({@link DisabledException}) u otros fallos de autenticación.
     * </p>
     *
     * @param ex      excepción lanzada por {@code AuthenticationManager}
     * @param request petición HTTP entrante
     * @return respuesta JSON con estado {@code 401}
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        String message = switch (ex) {
            case BadCredentialsException ignored -> "Email o contraseña incorrectos";
            case DisabledException ignored -> "La cuenta del usuario está inactiva";
            default -> "No se pudo autenticar la solicitud";
        };
        return build(HttpStatus.UNAUTHORIZED, message, request);
    }

    /**
     * Responde con el código HTTP definido en excepciones de negocio {@link ResponseStatusException}.
     * <p>
     * Se dispara, por ejemplo, cuando {@code AuthService.refresh} rechaza un Refresh Token
     * inválido, revocado o expirado con {@code 401 Unauthorized}.
     * </p>
     *
     * @param ex      excepción con código HTTP y motivo explícito
     * @param request petición HTTP entrante
     * @return respuesta JSON con el estado y mensaje de la excepción
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        return build(status, message, request);
    }

    /**
     * Responde con {@code 403 Forbidden} cuando un usuario ya autenticado intenta ejecutar
     * un método protegido con {@code @PreAuthorize} sin tener el rol o permiso requerido.
     *
     * @param ex      excepción de autorización lanzada por Spring Security
     * @param request petición HTTP entrante
     * @return respuesta JSON con estado {@code 403}
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "No tenés permisos para realizar esta acción", request);
    }

    /**
     * Responde con {@code 400 Bad Request} cuando fallan las anotaciones de validación
     * ({@code @NotBlank}, {@code @Email}, {@code @Positive}, etc.) en un DTO anotado con {@code @Valid}.
     *
     * @param ex      excepción con la lista de errores de vinculación
     * @param request petición HTTP entrante
     * @return respuesta JSON con estado {@code 400} y el mapa {@code fieldErrors}
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ApiErrorResponse body = ApiErrorResponse.ofValidation(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Error de validación en los datos enviados",
                request.getRequestURI(),
                errors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * Responde con {@code 400 Bad Request} cuando el cuerpo JSON está mal formado,
     * vacío o contiene tipos de datos incompatibles (por ejemplo, texto en un campo numérico).
     *
     * @param ex      excepción de deserialización de Jackson
     * @param request petición HTTP entrante
     * @return respuesta JSON con estado {@code 400}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableJson(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "El cuerpo JSON es inválido o tiene tipos de datos incorrectos", request);
    }

    // Responde 404 cuando no se encuentra un recurso por ID
    @ExceptionHandler({EntityNotFoundException.class, ResourceNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(RuntimeException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // Responde 409, 422 o 400 según la regla de negocio violada
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getMessage(), request);
    }

    // Responde 409 ante conflictos de estado en entidades o servicios
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalState(IllegalStateException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // Responde 400 ante argumentos inválidos
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // Responde 409 si falla una restricción UNIQUE o FK en PostgreSQL
// Responde 409 si falla una restricción UNIQUE, FK o CHECK en PostgreSQL
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Violación de integridad en {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "Conflicto de integridad: el registro ya existe o está referenciado", request);
    }

    // Responde 400 si falta un @RequestParam o no coincide su tipo (Long, UUID, fecha)
    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiErrorResponse> handleInvalidParams(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Parámetros de solicitud faltantes o con formato inválido", request);
    }

    // Responde 405 cuando el verbo HTTP no coincide con el endpoint
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request
    ) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP no permitido para este endpoint", request);
    }

    // Responde 404 cuando la ruta solicitada no existe
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request
    ) {
        return build(HttpStatus.NOT_FOUND, "Recurso o ruta no encontrada", request);
    }

    // Responde 413 cuando un archivo subido (ej. Excel) excede el límite configurado
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex, HttpServletRequest request
    ) {
        return build(HttpStatus.CONTENT_TOO_LARGE, "El archivo supera el tamaño máximo permitido (10 MB)", request);
    }

    // Responde 409 ante conflictos de concurrencia / locks pesimistas u optimistas
    @ExceptionHandler({
            ObjectOptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class,
            CannotAcquireLockException.class
    })
    public ResponseEntity<ApiErrorResponse> handleLockingConflict(
            RuntimeException ex, HttpServletRequest request
    ) {
        log.warn("Conflicto de concurrencia en {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.CONFLICT, "Conflicto de concurrencia: reintentá la operación", request);
    }

    // Responde 400 ante errores de validación en parámetros de método
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(
            HandlerMethodValidationException ex, HttpServletRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, "Error de validación en los parámetros enviados", request);
    }


    /**
     * Captura cualquier excepción no controlada y responde con {@code 500 Internal Server Error}
     * sin filtrar trazas internas al cliente.
     *
     * @param ex      excepción inesperada
     * @param request petición HTTP entrante
     * @return respuesta JSON genérica con estado {@code 500}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno inesperado en el servidor", request);
    }

    private ResponseEntity<ApiErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
        ApiErrorResponse body = ApiErrorResponse.of(
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }


}