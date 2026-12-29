    package com.doulos.agora_pos.shared.exception;

    import com.fasterxml.jackson.annotation.JsonInclude;
    import io.swagger.v3.oas.annotations.media.Schema;

    import java.time.OffsetDateTime;
    import java.time.ZoneOffset;
    import java.util.Map;

    /**
     * Estructura JSON estándar para todas las respuestas de error HTTP de Ágora POS.
     * <p>
     * Garantiza que tanto los errores capturados en los filtros de Spring Security
     * ({@code 401}, {@code 403}) como los lanzados desde controladores y servicios
     * ({@code 400}, {@code 401}, {@code 403}, {@code 404}, {@code 500}) compartan
     * exactamente el mismo contrato para el cliente.
     * </p>
     *
     * @param timestamp   instante exacto en UTC en el que ocurrió el error
     * @param status      código de estado HTTP numérico (ej. {@code 400}, {@code 401}, {@code 403})
     * @param error       descripción estándar del estado HTTP (ej. {@code "Unauthorized"})
     * @param message     mensaje legible explicando la causa del fallo
     * @param path        ruta de la petición que originó el error (ej. {@code "/api/auth/login"})
     * @param fieldErrors mapa opcional con errores por campo en validaciones {@code @Valid};
     *                    se omite del JSON si es {@code null}
     */
    @Schema(description = "Estructura JSON estándar para todas las respuestas de error HTTP de Ágora POS")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ApiErrorResponse(
            @Schema(description = "Instante exacto en UTC en el que ocurrió el error", example = "2026-12-29T13:42:05.701Z")
            OffsetDateTime timestamp,
            @Schema(description = "Código de estado HTTP numérico", example = "400")
            int status,
            @Schema(description = "Descripción estándar del estado HTTP", example = "Bad Request")
            String error,
            @Schema(description = "Mensaje legible explicando la causa del fallo", example = "Error de validación en los datos enviados")
            String message,
            @Schema(description = "Ruta de la petición que originó el error", example = "/api/cajas")
            String path,
            @Schema(description = "Mapa opcional de errores por campo en validaciones @Valid (omitido si es null)", example = "{\"cuentaFondoId\": \"La cuenta de fondo es obligatoria\"}")
            Map<String, String> fieldErrors
    ) {

        /**
         * Construye una respuesta de error general sin detalle de campos individuales.
         *
         * @param status  código HTTP
         * @param error   nombre estándar del estado HTTP
         * @param message detalle del error para mostrar o registrar
         * @param path    URI solicitada
         * @return instancia lista para serializar a JSON
         */
        public static ApiErrorResponse of(int status, String error, String message, String path) {
            return new ApiErrorResponse(OffsetDateTime.now(ZoneOffset.UTC), status, error, message, path, null);
        }

        /**
         * Construye una respuesta de error de validación ({@code 400 Bad Request}) incluyendo
         * el detalle por cada campo inválido.
         *
         * @param status      código HTTP (habitualmente {@code 400})
         * @param error       nombre estándar del estado HTTP
         * @param message     resumen del fallo de validación
         * @param path        URI solicitada
         * @param fieldErrors mapa {@code campo -> mensaje de error}
         * @return instancia lista para serializar a JSON
         */
        public static ApiErrorResponse ofValidation(
                int status,
                String error,
                String message,
                String path,
                Map<String, String> fieldErrors
        ) {
            return new ApiErrorResponse(OffsetDateTime.now(ZoneOffset.UTC), status, error, message, path, fieldErrors);
        }
    }