# Arquitectura del Backend: Organización Modular (*Package by Feature*)

**Proyecto:** Ágora POS
**Documento:** `02-arquitectura-modular.md`
**Stack:** Java 21 + Spring Boot + PostgreSQL

---

## 1. Decisión Arquitectónica

Para el desarrollo del backend de **Ágora POS** se optó por una **Arquitectura Modular (*Package by Feature / Domain*)** en lugar de una organización tradicional por capas horizontales (*Package by Layer* / MVC clásico).

Dado que el modelo de datos cuenta con **29 tablas interconectadas** (ventas, compras, caja, tesorería, catálogo, promociones, stock, cuentas corrientes y contabilidad de partida doble), agrupar el código por dominio funcional garantiza escalabilidad, bajo acoplamiento y mantenimiento ágil.

---

## 2. ¿Por qué descartar la estructura MVC horizontal tradicional?

En proyectos pequeños (3 a 6 tablas), la estructura clásica por capas técnicas resulta simple e intuitiva:

```text
com.doulos.agora_pos/
├── controllers/      # 25+ clases mezcladas (VentaController, CajaController, RolController...)
├── services/         # 30+ clases mezcladas
├── repositories/     # 30+ interfaces mezcladas
├── entities/         # 30+ entidades mezcladas
└── dtos/             # 60+ records/clases de Request y Response mezcladas
```

Sin embargo, en un sistema empresarial como Ágora, este enfoque presenta problemas críticos:

1. **Saturación de paquetes:** Tener 30 o más archivos dentro de `entities/`, `repositories/` o `dtos/` dificulta encontrar clases rápidamente y obliga a depender constantemente del buscador del IDE.
2. **Bajo nivel de cohesión:** Clases que trabajan juntas en una misma operación (por ejemplo, `Venta`, `VentaItem`, `VentaPago`, `VentaService` y `CrearVentaRequest`) quedan dispersas en cinco carpetas distintas.
3. **Falta de encapsulamiento real:** Al estar en paquetes separados, todas las clases auxiliares, mappers o validadores internos deben declararse `public` para que otra capa pueda verlos, exponiendo detalles internos a todo el proyecto.
4. **Dificultad para escalar o refactorizar:** Modificar una regla de negocio implica saltar entre múltiples carpetas y aumenta el riesgo de generar dependencias circulares entre servicios.

---

## 3. Estructura Elegida: Organización por Módulos

Cada paquete raíz representa un **módulo funcional del negocio** con alta cohesión interna, manteniendo adentro sus propias subcapas (`controller`, `service`, `repository`, `entity`, `dto`, `security`) acotadas a unas pocas clases:

```text
com.doulos.agora_pos/
├── shared/                  # Infraestructura transversal (sin lógica de negocio ni imports de módulos)
│   ├── config/              # OpenApiConfig, JacksonConfig
│   ├── exception/           # ApiErrorResponse, GlobalExceptionHandler, BusinessException, ResourceNotFoundException
│   └── dto/                 # PageResponse
│
├── auth/                    # Autenticación, JWT, sesiones y RBAC
│   ├── controller/          # AuthController, UsuarioController, RolController
│   ├── service/             # AuthService, JwtService, UsuarioDetailsService, UsuarioService
│   ├── repository/          # UsuarioRepository, RolRepository, PermisoRepository, UsuarioSesionRepository
│   ├── entity/              # Usuario, Rol, Permiso, UsuarioSesion
│   ├── dto/                 # LoginRequest, RefreshTokenRequest, AuthResponse, UsuarioActualResponse
│   └── security/            # SecurityConfig, JwtAuthenticationFilter, JwtAuthenticationEntryPoint, JwtAccessDeniedHandler
│
├── configuracion/           # Parámetros globales del local (singleton id = 1)
├── catalogo/                # Productos, códigos/bultos, categorías, rubros, promociones e historial de precios
├── stock/                   # Kardex inmutable (movimientos_stock) y cálculo de existencias
├── contabilidad/            # Plan de cuentas, cuentas automáticas, cuentas de fondo y asientos de partida doble
├── caja/                    # Cajas físicas, apertura/cierre de turnos (sesiones_caja), medios de pago y movimientos de fondo
├── clientes/                # Padrón de clientes, límites de crédito y cobros de cuenta corriente
├── proveedores/             # Padrón de proveedores y saldos
├── ventas/                  # Facturación en mostrador, pagos múltiples, anulaciones y devoluciones
└── compras/                 # Ingreso de mercadería por bulto, pagos a proveedores y anulaciones
```

### Anatomía interna de un módulo (Ejemplo: `ventas/`)

Dentro de cada módulo se conserva la separación de responsabilidades estándar de Spring Boot, pero limitada estrictamente a su contexto:

```text
ventas/
├── controller/
│   ├── VentaController.java
│   └── DevolucionController.java
├── service/
│   ├── VentaService.java
│   └── DevolucionService.java
├── repository/
│   ├── VentaRepository.java
│   └── DevolucionRepository.java
├── entity/
│   ├── Venta.java
│   ├── VentaItem.java
│   ├── VentaPago.java
│   ├── Devolucion.java
│   ├── DevolucionItem.java
│   └── EstadoOperacion.java
└── dto/
    ├── CrearVentaRequest.java
    ├── AnularVentaRequest.java
    └── VentaResponse.java
```

---

## 4. Mapeo de Esquema SQL a Módulos (`V1__init_schema.sql`)

Cada módulo es dueño exclusivo de un bloque lógico de tablas y tipos enumerados de PostgreSQL:

| Módulo              | Tablas y ENUMs asignados                                                                                                                                              | Responsabilidad principal                                                                  |
| :------------------ | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :----------------------------------------------------------------------------------------- |
| **`shared`**        | *(Sin tablas)*                                                                                                                                                        | Manejo global de excepciones, paginación y configuración base.                             |
| **`auth`**          | `usuarios`, `sesiones_usuario`, `roles`, `permisos`, `usuario_roles`, `rol_permisos`                                                                                  | Autenticación JWT, refresh tokens, permisos granulares y Spring Security.                  |
| **`configuracion`** | `configuracion_local`                                                                                                                                                 | Parámetros globales del local (`limite_credito_default`, `permite_stock_negativo`).        |
| **`catalogo`**      | `categorias`, `rubros`, `productos`, `producto_codigos`, `historial_precios`, `promociones`, `promocion_productos`, `unidad_medida`, `tipo_promocion`                 | Maestro de productos, códigos EAN-13/bultos, precios y reglas de promociones.              |
| **`stock`**         | `movimientos_stock`, `tipo_movimiento_stock`, `direccion_movimiento_stock`                                                                                            | Kardex inmutable y actualización atómica de `productos.stock_actual`.                      |
| **`contabilidad`**  | `cuentas_contables`, `cuentas_automaticas`, `cuentas_fondo`, `asientos_contables`, `lineas_asiento`, `concepto_contable`, `tipo_cuenta_contable`, `tipo_cuenta_fondo` | Plan de cuentas, saldos de fondos (efectivo/banco/billetera) y asientos de partida doble.  |
| **`caja`**          | `cajas`, `sesiones_caja`, `medios_pago`, `movimientos_fondo`, `estado_caja`, `forma_pago`, `tipo_movimiento_fondo`                                                    | Cajas físicas, apertura/cierre de turnos, medios de pago y movimientos manuales de fondos. |
| **`clientes`**      | `clientes`, `cobros_cliente`                                                                                                                                          | Padrón de fiados, validación de límite de crédito y cobros de cuenta corriente.            |
| **`proveedores`**   | `proveedores`                                                                                                                                                         | Padrón de proveedores y actualización de deuda (`proveedores.saldo`).                      |
| **`ventas`**        | `ventas`, `venta_items`, `venta_pagos`, `devoluciones`, `devolucion_items`, `estado_operacion`                                                                        | Facturación en mostrador, pagos multimedio, anulaciones y devoluciones.                    |
| **`compras`**       | `compras`, `compra_items`, `compra_pagos`, `estado_pago`                                                                                                              | Ingreso de mercadería por bulto, pagos a facturas de proveedores y anulaciones.            |

---

## 5. Reglas de Funcionamiento y Orden entre Módulos

Para que la modularización mantenga el proyecto limpio a medida que crece, se aplican cuatro reglas de diseño:

### A. Jerarquía de dependencias unidireccional
Los módulos se organizan en cuatro niveles estrictos siguiendo la dirección de las claves foráneas (FK) del esquema SQL para evitar dependencias circulares (`BeanCurrentlyInCreationException` en Spring):

* **Nivel 0 — Infraestructura pura (`shared/`):** No importa absolutamente nada de ningún módulo de dominio. Por este motivo, `SecurityConfig` y los filtros JWT viven dentro de `auth/security/` y no en `shared/config/`.
* **Nivel 1 — Núcleo base (`auth/`, `configuracion/`):** Solo consumen `shared/` (por ejemplo, `ApiErrorResponse`), sin depender de ningún módulo de negocio.
* **Nivel 2 — Maestros, tesorería y motores centrales (`catalogo/`, `contabilidad/`, `caja/`, `stock/`, `clientes/`, `proveedores/`):** Proveen servicios atómicos y nunca importan clases de `ventas/` ni `compras/`.
  * `catalogo` y `contabilidad` solo dependen del Nivel 1.
  * `caja` depende de `contabilidad` (`CuentaFondo`) y `auth`.
  * `stock` depende de `catalogo` (`Producto`) y `auth`.
  * `clientes` depende de `configuracion`, `caja` (`SesionCaja`), `contabilidad` y `auth` (para validar créditos y registrar cobros independientes en `cobros_cliente`).
  * `proveedores` solo depende de `shared`.
* **Nivel 3 — Módulos operativos (`ventas/`, `compras/`):** Orquestan las transacciones de negocio consumiendo los servicios del Nivel 2 dentro de una misma transacción `@Transactional`, sin importar nunca nada el uno del otro.

### B. Un repositorio por Agregado (DDD práctico)
No se crea un `Repository` por cada tabla de la base de datos, sino **uno por raíz de agregado**:
* `VentaRepository` gestiona `Venta` junto con sus colecciones hijas `VentaItem` y `VentaPago` mediante `CascadeType.ALL`.
* `AsientoContableRepository` gestiona `AsientoContable` y sus `LineaAsiento`.
* Esto evita que otro módulo inserte líneas sueltas sin pasar por las validaciones de la cabecera.

### C. Comunicación entre módulos mediante Servicios y DTOs
* Un módulo nunca accede directamente al `Repository` de otro módulo; siempre invoca a su `Service` público (por ejemplo, `VentaService` llama a `StockService.registrarSalidaVenta(...)`, `ClienteService.registrarDeuda(...)` y `ContabilidadService.registrarAsientoVenta(...)`).
* En relaciones hacia módulos inferiores de solo auditoría o referencia (`usuarioId`, `sesionCajaId`), se prioriza mapear el `Long` escalar o `@ManyToOne(fetch = FetchType.LAZY)` según necesidad, apoyándose en las restricciones `FOREIGN KEY` de PostgreSQL.
* Las clases auxiliares internas de un módulo (calculadores de promociones, mappers internos) se declaran sin modificador `public` (*package-private*) siempre que sea posible, protegiendo la API interna del módulo.

### D. Trazabilidad directa con el esquema SQL
Cada módulo corresponde a un bloque lógico del script `V1__init_schema.sql` de Flyway, lo que facilita auditar qué entidades Java validan cada grupo de tablas en PostgreSQL.