package com.doulos.agora_pos.shared.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyExceptionController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("BadCredentialsException responde 401 con mensaje amigable")
    void badCredentials_devuelve401() throws Exception {
        mockMvc.perform(get("/test-errors/bad-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Email o contraseña incorrectos"))
                .andExpect(jsonPath("$.path").value("/test-errors/bad-credentials"));
    }

    @Test
    @DisplayName("DisabledException responde 401 indicando usuario inactivo")
    void disabledUser_devuelve401() throws Exception {
        mockMvc.perform(get("/test-errors/disabled"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("La cuenta del usuario está inactiva"));
    }

    @Test
    @DisplayName("ResponseStatusException respeta estado y motivo")
    void responseStatus_devuelveEstadoYMotivo() throws Exception {
        mockMvc.perform(get("/test-errors/response-status"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("La sesión expiró"));
    }

    @Test
    @DisplayName("AccessDeniedException responde 403 con mensaje estándar")
    void accessDenied_devuelve403() throws Exception {
        mockMvc.perform(get("/test-errors/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("No tenés permisos para realizar esta acción"));
    }

    @Test
    @DisplayName("MethodArgumentNotValidException responde 400 con fieldErrors")
    void validationError_devuelve400ConDetallePorCampo() throws Exception {
        String body = """
                {
                  "nombre": "   ",
                  "monto": -10
                }
                """;

        mockMvc.perform(post("/test-errors/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Error de validación en los datos enviados"))
                .andExpect(jsonPath("$.fieldErrors.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.fieldErrors.monto").value("El monto debe ser positivo"));
    }

    @Test
    @DisplayName("HttpMessageNotReadableException responde 400 ante JSON inválido")
    void unreadableJson_devuelve400() throws Exception {
        mockMvc.perform(post("/test-errors/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": \"ok\", \"monto\": \"no-numerico\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El cuerpo JSON es inválido o tiene tipos de datos incorrectos"));
    }

    @Test
    @DisplayName("MissingServletRequestParameterException responde 400 si falta query param")
    void missingParam_devuelve400() throws Exception {
        mockMvc.perform(get("/test-errors/param-requerido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parámetros de solicitud faltantes o con formato inválido"));
    }

    @Test
    @DisplayName("MethodArgumentTypeMismatchException responde 400 si el path param no es Long")
    void typeMismatch_devuelve400() throws Exception {
        mockMvc.perform(get("/test-errors/recurso/no-es-numero"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Parámetros de solicitud faltantes o con formato inválido"));
    }

    @Test
    @DisplayName("HttpRequestMethodNotSupportedException responde 405")
    void methodNotSupported_devuelve405() throws Exception {
        mockMvc.perform(post("/test-errors/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value("Método HTTP no permitido para este endpoint"));
    }

    @Test
    @DisplayName("ResourceNotFoundException y EntityNotFoundException responden 404")
    void notFound_devuelve404() throws Exception {
        mockMvc.perform(get("/test-errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Producto no encontrado"));

        mockMvc.perform(get("/test-errors/entity-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Asiento inexistente"));
    }

    @Test
    @DisplayName("BusinessException respeta su HttpStatus (422 y 409)")
    void businessException_devuelveStatusConfigurado() throws Exception {
        mockMvc.perform(get("/test-errors/business-422"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Saldo insuficiente"));

        mockMvc.perform(get("/test-errors/business-409"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Sesión ya cerrada"));
    }

    @Test
    @DisplayName("IllegalStateException responde 409")
    void illegalState_devuelve409() throws Exception {
        mockMvc.perform(get("/test-errors/illegal-state"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("No se puede revertir un contra-asiento"));
    }

    @Test
    @DisplayName("IllegalArgumentException responde 400")
    void illegalArgument_devuelve400() throws Exception {
        mockMvc.perform(get("/test-errors/bad-arg"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cantidad inválida"));
    }

    @Test
    @DisplayName("DataIntegrityViolationException responde 409 sin exponer SQL")
    void dataIntegrity_devuelve409SinFiltrarSql() throws Exception {
        mockMvc.perform(get("/test-errors/db-conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Conflicto de integridad: el registro ya existe o está referenciado"))
                .andExpect(jsonPath("$.message", not(containsString("uq_clientes_dni"))));
    }

    @Test
    @DisplayName("Excepción no controlada responde 500 sin filtrar detalles internos")
    void unexpected_devuelve500Generico() throws Exception {
        mockMvc.perform(get("/test-errors/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Error interno inesperado en el servidor"))
                .andExpect(jsonPath("$.message", not(containsString("Fallo interno"))));
    }

    record DummyRequest(
            @NotBlank(message = "El nombre es obligatorio")
            String nombre,

            @Positive(message = "El monto debe ser positivo")
            BigDecimal monto
    ) {}

    @RestController
    @RequestMapping("/test-errors")
    static class DummyExceptionController {

        @GetMapping("/bad-credentials")
        void badCredentials() {
            throw new BadCredentialsException("Bad credentials");
        }

        @GetMapping("/disabled")
        void disabled() {
            throw new DisabledException("User is disabled");
        }

        @GetMapping("/response-status")
        void responseStatus() {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión expiró");
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new AccessDeniedException("Access is denied");
        }

        @PostMapping("/validar")
        void validar(@Valid @RequestBody DummyRequest dto) {
        }

        @GetMapping("/param-requerido")
        void paramRequerido(@RequestParam String desde) {
        }

        @GetMapping("/recurso/{id}")
        void recurso(@PathVariable Long id) {
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Producto no encontrado");
        }

        @GetMapping("/entity-not-found")
        void entityNotFound() {
            throw new EntityNotFoundException("Asiento inexistente");
        }

        @GetMapping("/business-422")
        void business422() {
            throw BusinessException.unprocessable("Saldo insuficiente");
        }

        @GetMapping("/business-409")
        void business409() {
            throw BusinessException.conflict("Sesión ya cerrada");
        }

        @GetMapping("/illegal-state")
        void illegalState() {
            throw new IllegalStateException("No se puede revertir un contra-asiento");
        }

        @GetMapping("/bad-arg")
        void badArg() {
            throw new IllegalArgumentException("Cantidad inválida");
        }

        @GetMapping("/db-conflict")
        void dbConflict() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint uq_clientes_dni");
        }

        @GetMapping("/boom")
        void boom() {
            throw new NullPointerException("Fallo interno sensible");
        }
    }
}