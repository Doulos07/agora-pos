- **Proyecto:** Ágora POS (`agora-backend`)
- **Stack:** Java 21 · Spring Boot · Maven · PostgreSQL
- **Versión del documento:** v1.0
- **Última actualización:** 2026-12-07

## 1. Propósito

Documentar las dependencias elegidas para el backend y el motivo técnico por el cual se incluye cada una, evitando agregar librerías innecesarias y dejando explícito cómo se conectan con la arquitectura y las reglas de negocio del sistema.

---

## 2. Dependencias base (Spring Initializr)

| Dependencia | Artefacto Maven | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **Spring Web** | `spring-boot-starter-web` | Expone la API REST (`/api/ventas`, `/api/productos`, etc.), serializa/deserializa JSON con Jackson y maneja controladores, filtros HTTP y códigos de estado. |
| **Spring Data JPA** | `spring-boot-starter-data-jpa` | Provee repositorios, manejo declarativo de transacciones (`@Transactional`), bloqueos pesimistas (`@Lock(PESSIMISTIC_WRITE)`) para stock/saldos y mapeo ORM con Hibernate. |
| **PostgreSQL Driver** | `org.postgresql:postgresql` | Driver JDBC oficial para conectar Spring Boot con PostgreSQL y soportar tipos nativos (`numeric`, `timestamptz`, `uuid`, enums). |
| **Flyway Migration** | `flyway-core` + `flyway-database-postgresql` | Versiona el esquema SQL real en `db/migration`. Es indispensable porque Hibernate no genera índices únicos parciales (`WHERE estado = 'ABIERTA'`), `CHECK` complejos ni triggers de inmutabilidad en `asientos_contables` y `movimientos_stock`. |
| **Spring Security** | `spring-boot-starter-security` | Gestiona la autenticación (hash de contraseñas con BCrypt) y la autorización fina por permisos (`recurso:accion`, ej. `ventas:anular`) en cada endpoint. |
| **Validation** | `spring-boot-starter-validation` | Valida los DTOs de entrada antes de llegar al servicio (`@Valid`, `@NotNull`, `@Positive`, `@DecimalMin`), devolviendo errores `400`/`422` consistentes. |
| **Lombok** | `org.projectlombok:lombok` | Reduce código repetitivo en entidades, DTOs y servicios (`@RequiredArgsConstructor`, `@Getter`, `@Builder`), manteniendo el código limpio y legible. |
| **Spring Boot Actuator** | `spring-boot-starter-actuator` | Expone el endpoint `/actuator/health` para que Docker Compose verifique si el backend levantó correctamente y monitoree su estado en el servidor local. |

---

## 3. Dependencias adicionales (`pom.xml`)

Estas dependencias se agregan manualmente luego de inicializar el proyecto:

| Dependencia | Artefacto Maven | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **JWT (JJWT)** | `io.jsonwebtoken:jjwt-api` (+ `jjwt-impl` y `jjwt-jackson`) | Firma y valida los *Access Tokens* de vida corta (stateless) que se combinan con los *Refresh Tokens* revocables almacenados en `sesiones_usuario`. |
| **SpringDoc OpenAPI** | `org.springdoc:springdoc-openapi-starter-webmvc-ui` | Genera automáticamente la documentación Swagger UI a partir de los controladores, facilitando las pruebas de endpoints y la integración con el frontend en React. |

---

## 4. Dependencias de testing

| Dependencia | Artefacto Maven | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **Spring Boot Test** | `spring-boot-starter-test` | Incluye JUnit 5, Mockito y MockMvc para tests unitarios de reglas de negocio (promociones, cálculos de caja, partida doble) y pruebas de controladores. |
| **Spring Security Test** | `spring-security-test` | Permite simular usuarios y permisos (`@WithMockUser`) al probar endpoints protegidos. |
| **Testcontainers (opcional recomendado)** | `org.testcontainers:postgresql` | Levanta un PostgreSQL real en Docker durante los tests de integración para validar migraciones de Flyway, `CHECK`, triggers y concurrencia sin depender de H2. |

---

## 5. Reglas de configuración clave

- **`spring.jpa.hibernate.ddl-auto=validate`:** Hibernate solo valida que las entidades Java coincidan con el esquema; **nunca** crea ni modifica tablas. Toda evolución de la base de datos pasa exclusivamente por scripts de Flyway (`V1__...`, `V2__...`).
- **Zona horaria en JVM / JDBC:** La aplicación opera internamente en UTC (`timestamptz`) y aplica `configuracion_local.zona_horaria` al calcular cortes diarios para reportes.
- **Perfiles (`application-dev.yml` / `application-prod.yml`):** Swagger UI y logs detallados de SQL se habilitan solo en `dev`; en `prod` (servidor LAN del local) se desactivan para reducir exposición y ruido en disco.
