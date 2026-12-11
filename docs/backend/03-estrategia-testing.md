# Estrategia de Testing y Base de Datos de Pruebas

- **Proyecto:** Ágora POS (`agora-backend`)
- **Stack:** Java 21 · Spring Boot · Maven · PostgreSQL
- **Documento:** `03-estrategia-testing.md`
- **Versión del documento:** v1.0

---

## 1. Propósito

Definir cómo se estructuran, configuran y ejecutan las pruebas automatizadas del backend de **Ágora POS**, estableciendo reglas claras sobre cuándo usar mocks en memoria y cuándo ejecutar pruebas contra PostgreSQL real para validar restricciones de base de datos, migraciones de Flyway y seguridad.

---

## 2. Base de Datos de Testing (`agora_test_db`)

### ¿Por qué PostgreSQL real y no H2 en memoria?
En Ágora POS **se descarta H2** porque el esquema definido en `V1__init_schema.sql` utiliza características nativas de PostgreSQL que no son compatibles con bases embebidas:
- Tipos `ENUM` nativos y funciones como `num_nonnulls(...)`.
- Extensión `pg_trgm` e índices GIN/parciales (`WHERE estado = 'ABIERTA'`).
- Triggers de inmutabilidad (`DEFERRABLE`) en kardex y asientos contables.

### ¿Por qué `application-test.properties` y no `.env.test`?
Spring Boot resuelve la configuración de pruebas mediante perfiles (`@ActiveProfiles("test")`), cargando automáticamente `src/test/resources/application-test.properties` y sobrescribiendo las propiedades de desarrollo sin depender de archivos `.env` externos.

### Creación única de la base de datos local
En el servidor PostgreSQL local se crea una base aislada una sola vez para todo el proyecto:

```bash
sudo -u postgres psql -c "CREATE DATABASE agora_test_db;"
```

*(Nota: No se ejecutan scripts SQL manualmente; al iniciar el primer test de integración, **Flyway** aplica automáticamente `V1__init_schema.sql`, `V2__seed_inicial.sql` y las migraciones sucesivas).*

### Configuración en `src/test/resources/application-test.properties`

```properties
# Base de datos aislada para tests de integración
spring.datasource.url=jdbc:postgresql://localhost:5432/agora_test_db
spring.datasource.username=<usuario_postgres_local>
spring.datasource.password=<password_postgres_local>

# Ejecuta migraciones de Flyway automáticamente
spring.flyway.enabled=true

# Clave secreta exclusiva para el entorno de pruebas (>= 64 bytes para HS512)
app.jwt.secret=Y2xhdmVTZWNyZXRhRGVUZXN0UGFyYUFnb3JhUG9zU3VwZXJtYXJrZXRDb25BbE1lbm9zNjRCeXRlczEyMzQ=
app.jwt.access-expiration-ms=900000
```

*(Este archivo contiene credenciales locales y nunca debe subir secretos productivos al repositorio).*

---

## 3. Niveles de Testing por Módulo

Cada módulo funcional (`auth`, `catalogo`, `stock`, `caja`, `ventas`, `contabilidad`) combina dos niveles de pruebas:

| Nivel | Anotaciones clave | Usa `agora_test_db` | Qué valida |
| --- | --- | --- | --- |
| **1. Tests Unitarios** (`*ServiceTest`, `*FilterTest`, `*ControllerExceptionTest`) | `@ExtendWith(MockitoExtension.class)` · `MockMvcBuilders.standaloneSetup` | **No** (corren en memoria en milisegundos) | Lógica de negocio pura (cálculo de promociones, precios por peso, partida doble), filtros JWT, manejo de excepciones JSON (`400`, `401`, `403`) y validaciones `@Valid`. |
| **2. Tests de Integración** (`*IntegrationTest`) | `@SpringBootTest` · `@ActiveProfiles("test")` · `@Transactional` | **Sí** | Flujo completo HTTP → Spring Security → Servicio → JPA → PostgreSQL, verificando migraciones de Flyway, permisos `@PreAuthorize`, constraints `CHECK` y triggers. |

### Aislamiento de datos mediante `@Transactional`
Todos los tests de integración llevan `@Transactional` a nivel de clase o método. Spring abre una transacción al iniciar cada `@Test` y ejecuta un **rollback automático al finalizar**, manteniendo `agora_test_db` limpia con los datos base de Flyway entre ejecuciones.

### Regla para controladores aislados con `@AuthenticationPrincipal`
Cuando se prueba un controlador con `MockMvcBuilders.standaloneSetup(...)` sin levantar todo el contexto de Spring Security, se debe registrar explícitamente el resolver de seguridad para inyectar el usuario autenticado:

```java
mockMvc = MockMvcBuilders.standaloneSetup(controller)
        .setControllerAdvice(new GlobalExceptionHandler())
        .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
        .build();
```

---

## 4. Organización de Carpetas (`src/test/java`)

La estructura de `src/test/java` replica exactamente los paquetes de `src/main/java` para mantener la cohesión por módulo:

```text
src/test/
├── java/com/doulos/agora_pos/
│   └── auth/
│       ├── AuthIntegrationTest.java            # Flujo end-to-end contra agora_test_db
│       ├── controller/
│       │   └── AuthControllerExceptionTest.java # Validaciones 400, 401, 204 y /me
│       ├── security/
│       │   ├── JwtAuthenticationFilterTest.java # Validación Bearer en SecurityContextHolder
│       │   └── SecurityHandlersTest.java        # Respuestas JSON 401 y 403 en filtros
│       └── service/
│           ├── AuthServiceTest.java             # Login, SHA-256, rotación y logout
│           ├── JwtServiceTest.java              # Firma HS512, claims y expiración
│           └── UsuarioDetailsServiceTest.java   # Carga de usuario con roles y permisos
└── resources/
    └── application-test.properties
```

---

## 5. Ejecución de Pruebas

Desde la raíz del backend (`backend/`):

```bash
# Ejecutar toda la suite (unitarios + integración)
./mvnw test

# Ejecutar únicamente los tests de un módulo específico
./mvnw test -Dtest="com.doulos.agora_pos.auth.**"
```
