- **Proyecto:** Ágora POS (`agora-backend`)
- **Stack:** Java 21 · Spring Boot · Maven · PostgreSQL
- **Versión del documento:** v1.1
- **Última actualización:** 2026-12-10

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
| **Spring Security** | `spring-boot-starter-security` | Gestiona la autenticación (hash de contraseñas con BCrypt) y la autorización fina por permisos (`RECURSO_ACCION`, ej. `VENTA_ANULAR`) en cada endpoint. |
| **Validation** | `spring-boot-starter-validation` | Valida los DTOs de entrada antes de llegar al servicio (`@Valid`, `@NotNull`, `@Positive`, `@DecimalMin`), devolviendo errores `400`/`422` consistentes. |
| **Lombok** | `org.projectlombok:lombok` | Reduce código repetitivo en entidades, DTOs y servicios (`@RequiredArgsConstructor`, `@Getter`, `@Builder`), manteniendo el código limpio y legible. |
| **Spring Boot Actuator** | `spring-boot-starter-actuator` | Expone el endpoint `/actuator/health` para que Docker Compose verifique si el backend levantó correctamente y monitoree su estado en el servidor local. |

---

## 3. Dependencias adicionales (`pom.xml`)

Estas dependencias se agregan manualmente luego de inicializar el proyecto:

| Dependencia | Artefacto Maven | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **JWT (JJWT)** | `io.jsonwebtoken:jjwt-api` (+ `jjwt-impl` y `jjwt-jackson`) | Firma y valida los *Access Tokens* de vida corta (stateless, HS512) que se combinan con los *Refresh Tokens* revocables almacenados con hash SHA-256 en `sesiones_usuario`. |
| **SpringDoc OpenAPI** | `org.springdoc:springdoc-openapi-starter-webmvc-ui` | Genera automáticamente la documentación Swagger UI a partir de los controladores, facilitando las pruebas de endpoints y la integración con el frontend en React. |

---

## 4. Dependencias y entorno de testing

| Componente | Artefacto / Recurso | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **Spring Boot Test** | `spring-boot-starter-test` | Incluye JUnit 5, Mockito y MockMvc para tests unitarios en memoria (reglas de negocio, filtros JWT, validación de DTOs y manejo de excepciones JSON). |
| **Spring Security Test** | `spring-security-test` | Provee `SecurityMockMvcConfigurers.springSecurity()` y resolvers para probar cadenas de filtros, `@AuthenticationPrincipal` y permisos `@PreAuthorize`. |
| **Base de pruebas PostgreSQL** | `agora_test_db` (`@ActiveProfiles("test")`) | Reemplaza a H2 usando una instancia local dedicada de PostgreSQL. Garantiza compatibilidad total con migraciones de Flyway, tipos `ENUM`, `pg_trgm`, `CHECK` y triggers sin overhead de contenedores extra. |

---

## 5. Reglas de configuración clave

- **`spring.jpa.hibernate.ddl-auto=validate`:** Hibernate solo valida que las entidades Java coincidan con el esquema; **nunca** crea ni modifica tablas. Toda evolución de la base de datos pasa exclusivamente por scripts de Flyway (`V1__...`, `V2__...`).
- **Zona horaria en JVM / JDBC:** La aplicación opera internamente en UTC (`timestamptz`) y aplica `configuracion_local.zona_horaria` al calcular cortes diarios para reportes.
- **Perfiles (`application.properties`, `application-test.properties`, `application-prod.properties`):**
  - **Desarrollo (`default`):** Swagger UI y logs detallados habilitados contra `agora_db`.
  - **Testing (`test`):** Apunta a `agora_test_db` con clave JWT propia y rollback transaccional por prueba (ver `03-estrategia-testing.md`).
  - **Producción (`prod`):** Desactiva Swagger UI y el log verboso de SQL en el servidor LAN del local para reducir exposición y escritura en disco.

---

| **Dependencia**                                   | **Artefacto Maven**                         | **Documentación oficial**                                                                                                                                              |
| ------------------------------------------------- | ------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Spring Boot (Web, Validation, Actuator, Test)** | `spring-boot-starter-*`                     | [https://docs.spring.io/spring-boot/reference/](https://docs.spring.io/spring-boot/reference/)                                                                         |
| **Spring Data JPA**                               | `spring-boot-starter-data-jpa`              | [https://docs.spring.io/spring-data/jpa/reference/](https://docs.spring.io/spring-data/jpa/reference/)                                                                 |
| **Spring Security**                               | `spring-boot-starter-security`              | [https://docs.spring.io/spring-security/reference/](https://docs.spring.io/spring-security/reference/)                                                                 |
| **PostgreSQL JDBC**                               | `org.postgresql:postgresql`                 | [https://jdbc.postgresql.org/documentation/](https://jdbc.postgresql.org/documentation/)                                                                               |
| **Flyway**                                        | `flyway-core`, `flyway-database-postgresql` | [https://documentation.red-gate.com/fd/redgate-flyway-documentation-138346877.html](https://documentation.red-gate.com/fd/redgate-flyway-documentation-138346877.html) |
| **Hibernate Validator**                           | `spring-boot-starter-validation`            | [https://hibernate.org/validator/documentation/](https://hibernate.org/validator/documentation/)                                                                       |
| **Lombok**                                        | `org.projectlombok:lombok`                  | [https://projectlombok.org/features/](https://projectlombok.org/features/)                                                                                             |
| **JJWT**                                          | `io.jsonwebtoken:jjwt-*`                    | [https://github.com/jwtk/jjwt](https://github.com/jwtk/jjwt)                                                                                                           |
| **SpringDoc OpenAPI**                             | `springdoc-openapi-starter-webmvc-ui`       | [https://springdoc.org/](https://springdoc.org/)                                                                                                                       |
| **Apache POI (`.xlsx`)**                          | `org.apache.poi:poi-ooxml`                  | [https://poi.apache.org/components/spreadsheet/](https://poi.apache.org/components/spreadsheet/)                                                                       |
| **JUnit / Mockito**                               | `spring-boot-starter-test`                  | [https://junit.org/junit5/docs/current/user-guide/](https://junit.org/junit5/docs/current/user-guide/) · [https://site.mockito.org/](https://site.mockito.org/)        |