package com.doulos.agora_pos.shared.config;

import com.doulos.agora_pos.shared.exception.ApiErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * Configuración central de OpenAPI 3 / Swagger UI para la API REST de Ágora POS.
 * <p>
 * Define los metadatos generales, el esquema de autenticación Bearer JWT,
 * el orden lógico de los tags y las respuestas estándar de error ({@code 401},
 * {@code 403} y {@code 500}) usando {@link ApiErrorResponse}.
 * </p>
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";
    private static final String API_ERROR_SCHEMA_REF = "#/components/schemas/ApiErrorResponse";

    @Bean
    public OpenAPI agoraOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ágora POS API")
                        .version("1.0.0")
                        .description("""
                                API REST de Ágora POS (Spring Boot 4 + Java 21 + PostgreSQL).

                                **Convenciones clave:**
                                - **Autenticación:** enviá `Authorization: Bearer <accessToken>` en los endpoints protegidos. Los endpoints `/api/auth/login`, `/api/auth/refresh` y `/api/auth/logout` son públicos.
                                - **Errores uniformes:** todas las respuestas `4xx`/`5xx` siguen el contrato `ApiErrorResponse` (con `fieldErrors` en validaciones `400`).
                                - **Idempotencia (`RN-SEG-07`):** las operaciones de ventas, devoluciones, cobros a clientes, compras, pagos a proveedores y movimientos de fondo requieren `idempotencyKey` (UUID).
                                - **Fechas:** `GET /api/ventas` recibe `desde`/`hasta` como `OffsetDateTime` ISO-8601; los demás reportes usan `LocalDate` (`YYYY-MM-DD`).
                                - **Códigos de barras:** tratar siempre como `string` para preservar ceros iniciales.
                                """)
                        .contact(new Contact().name("Equipo Ágora POS")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Access Token JWT obtenido en `POST /api/auth/login` o `POST /api/auth/refresh`.")))
                .tags(List.of(
                        new Tag().name("Autenticación").description("Inicio/cierre de sesión, rotación de refresh tokens y perfil actual"),
                        new Tag().name("Usuarios").description("Alta, edición, contraseñas y estado de usuarios del sistema"),
                        new Tag().name("Roles y permisos").description("Gestión de roles RBAC y catálogo de permisos"),
                        new Tag().name("Configuración local").description("Parámetros globales del comercio (zona horaria, moneda, etc.)"),
                        new Tag().name("Auditoría").description("Consulta inmutable de eventos auditados"),
                        new Tag().name("Cajas").description("ABM de cajas registradoras y su cuenta de fondo asociada"),
                        new Tag().name("Medios de pago").description("ABM de medios de pago, recargos y descuentos"),
                        new Tag().name("Sesiones de caja").description("Apertura/cierre operativo con arqueo ciego y auditoría administrativa"),
                        new Tag().name("Movimientos de fondo").description("Transferencias, aportes, ingresos, retiros y gastos (append-only)"),
                        new Tag().name("Productos").description("Catálogo, precios, historial, códigos de barras e importación/exportación Excel"),
                        new Tag().name("Categorías").description("ABM de categorías de productos"),
                        new Tag().name("Rubros").description("ABM de rubros comerciales para agrupación y liquidación"),
                        new Tag().name("Promociones").description("Alta, edición, consulta y activación/desactivación de promociones (con snapshot histórico en ventas)"),
                        new Tag().name("Stock").description("Kardex inmutable, mermas y ajustes de inventario"),
                        new Tag().name("Clientes").description("Padrón de clientes y límites de cuenta corriente"),
                        new Tag().name("Cobros a clientes").description("Consulta y registro idempotente de cobros de cuenta corriente"),
                        new Tag().name("Proveedores").description("Padrón de proveedores y control de saldos"),
                        new Tag().name("Compras").description("Registro de compras por bulto, pagos a proveedores y anulaciones"),
                        new Tag().name("Ventas").description("Simulación, registro idempotente, consulta y anulación de ventas"),
                        new Tag().name("Devoluciones").description("Consulta y registro idempotente de devoluciones"),
                        new Tag().name("Reportes de ventas").description("Reportes comerciales y liquidación por rubro"),
                        new Tag().name("Plan de cuentas").description("ABM del plan de cuentas contables (`/api/contabilidad/cuentas-contable`)"),
                        new Tag().name("Cuentas automáticas").description("Asignación de cuentas contables por concepto automático"),
                        new Tag().name("Cuentas de fondo").description("Cuentas de tesorería y fondos asociados a cajas/medios"),
                        new Tag().name("Asientos contables").description("Registro de asientos contables manuales"),
                        new Tag().name("Reportes contables").description("Libro diario, libro mayor y balance de sumas y saldos"),
                        new Tag().name("Reconciliación").description("Consulta y ejecución manual de reconciliación de cachés (solo SUPERADMIN)")
                ));
    }

    @Bean
    public OpenApiCustomizer defaultErrorResponsesCustomizer() {
        return openApi -> {
            Components resolvedComponents = openApi.getComponents();
            if (resolvedComponents == null) {
                resolvedComponents = new Components();
                openApi.setComponents(resolvedComponents);
            }
            final Components components = resolvedComponents;

            @SuppressWarnings("rawtypes")
            Map<String, Schema> errorSchemas = ModelConverters.getInstance().read(ApiErrorResponse.class);
            errorSchemas.forEach((name, schema) -> {
                if (components.getSchemas() == null || !components.getSchemas().containsKey(name)) {
                    components.addSchemas(name, schema);
                }
            });

            if (openApi.getPaths() == null) {
                return;
            }

            openApi.getPaths().values().forEach(pathItem -> pathItem.readOperations().forEach(operation -> {
                ApiResponses responses = operation.getResponses();
                if (responses == null) {
                    responses = new ApiResponses();
                    operation.setResponses(responses);
                }

                if (requiresAuthentication(operation)) {
                    responses.putIfAbsent("401", errorResponse("Token ausente, inválido o expirado"));
                    responses.putIfAbsent("403", errorResponse("No tenés permisos para realizar esta acción"));
                }

                responses.putIfAbsent("500", errorResponse("Error interno inesperado en el servidor"));
            }));
        };
    }

    private boolean requiresAuthentication(Operation operation) {
        // Una lista explícitamente vacía (@SecurityRequirements({})) indica endpoint público.
        List<SecurityRequirement> security = operation.getSecurity();
        return security == null || !security.isEmpty();
    }

    private ApiResponse errorResponse(String description) {
        Schema<?> schemaRef = new Schema<>().$ref(API_ERROR_SCHEMA_REF);
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(
                        org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                        new MediaType().schema(schemaRef)
                ));
    }
}
