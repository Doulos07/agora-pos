- **Proyecto:** Supermarket
- **Versión del documento:** v1.0
- **Estado:** Borrador
- **Última actualización:** 2026-12-15
- **Documentos base:** `01 - Contexto y Alcance.md` (v1.1) · `02 - Reglas de Negocio.md` (v1.2)

---

## 1. Convenciones y estados

### Prefijos de operaciones
- `CU-<MOD>-<NN>`: Caso de Uso transaccional completo (actor, precondiciones, flujo principal, alternativos, excepciones y postcondiciones).
- `CRUD-<MOD>-<NN>`: Tabla resumen de ABM simple (operación, permiso y reglas asociadas).
- `REP-<MOD>-<NN>`: Consulta o reporte operativo/contable.
- `JOB-<MOD>-<NN>`: Proceso automático programado en segundo plano.

### Estados de avance
`Pendiente` -> `Borrador` -> `Validado` -> `Implementado` -> `Testeado`

---

## 2. Índice de módulos

| Archivo                                 | Módulo                    | Contenido principal                                                             | Estado      |
| --------------------------------------- | ------------------------- | ------------------------------------------------------------------------------- | ----------- |
| `01 - CAJ - Cajas y Tesoreria.md`       | Cajas y Tesorería (`CAJ`) | Apertura, cierre con arqueo, movimientos de fondo, ABM cajas y cuentas de fondo | `Borrador`  |
| `02 - VEN - Ventas y Devoluciones.md`   | Ventas (`VEN`)            | Confirmar venta, anular venta, devoluciones                                     | `Borrador`  |
| `03 - FIA - Clientes y Fiados.md`       | Clientes y Fiados (`FIA`) | Cobros de cuenta corriente, ABM clientes y límites                              | `Pendiente` |
| `04 - COM - Proveedores y Compras.md`   | Compras (`COM`)           | Confirmar compra, pagos a proveedor, anular compra, ABM proveedores             | `Pendiente` |
| `05 - STK - Stock y Precios.md`         | Stock y Catálogo (`STK`)  | Mermas, ajustes, actualización de precios, ABM catálogo                         | `Pendiente` |
| `06 - PRO - Promociones y Recargos.md`  | Promociones (`PRO`)       | ABM promociones/combos, ABM medios de pago                                      | `Pendiente` |
| `07 - CON - Contabilidad y Reportes.md` | Contabilidad (`CON`)      | Asientos manuales, plan de cuentas, reportes clave, job de reconciliación       | `Pendiente` |
| `08 - SEG - Seguridad y Sesiones.md`    | Seguridad (`SEG`)         | Login, refresh/logout, ABM usuarios, roles y permisos                           | `Pendiente` |

---

## 3. Catálogo maestro de operaciones

### Cajas y Tesorería (`CAJ`)
| ID            | Operación                               | Tipo   | Actor / Permiso clave     | Archivo    | Estado         |
| ------------- | --------------------------------------- | ------ | ------------------------- | ---------- | -------------- |
| `CU-CAJ-01`   | Abrir sesión de caja                    | `CU`   | `VENDEDOR`                | `01 - CAJ` | `implementado` |
| `CU-CAJ-02`   | Cerrar sesión de caja (arqueo)          | `CU`   | `VENDEDOR`                | `01 - CAJ` | `implementado` |
| `CU-CAJ-03`   | Registrar movimiento de fondo           | `CU`   | `SUPERADMIN` / según tipo | `01 - CAJ` | `implementado` |
| `CRUD-CAJ-01` | ABM de cajas físicas y cuentas de fondo | `CRUD` | `SUPERADMIN`              | `01 - CAJ` | `Pendiente`    |

### Ventas y Devoluciones (`VEN`)
| ID          | Operación                                             | Tipo | Actor / Permiso clave                         | Archivo    | Estado      |
| ----------- | ----------------------------------------------------- | ---- | --------------------------------------------- | ---------- | ----------- |
| `CU-VEN-01` | Confirmar venta                                       | `CU` | `VENDEDOR` (`ventas:crear`)                   | `02 - VEN` | `Pendiente` |
| `CU-VEN-02` | Anular venta                                          | `CU` | `SUPERVISOR` / `SUPERADMIN` (`ventas:anular`) | `02 - VEN` | `Pendiente` |
| `CU-VEN-03` | Registrar devolución de venta                         | `CU` | `devoluciones:crear`                          | `02 - VEN` | `Pendiente` |
| `CU-VEN-04` | Previsualizar ticket de venta (simulación de carrito) | `CU` | `VENDEDOR` (`ventas:crear`)                   | `02 - VEN` | `Borrador`  |
### Clientes y Fiados (`FIA`)
| ID | Operación | Tipo | Actor / Permiso clave | Archivo | Estado |
| --- | --- | --- | --- | --- | --- |
| `CU-FIA-01` | Registrar cobro de cuenta corriente | `CU` | `VENDEDOR` | `03 - FIA` | `Pendiente` |
| `CRUD-FIA-01` | ABM de clientes y límite de crédito | `CRUD` | `VENDEDOR` (alta) / `SUPERADMIN` (límite) | `03 - FIA` | `Pendiente` |

### Proveedores y Compras (`COM`)
| ID | Operación | Tipo | Actor / Permiso clave | Archivo | Estado |
| --- | --- | --- | --- | --- | --- |
| `CU-COM-01` | Registrar y confirmar compra | `CU` | `SUPERVISOR` | `04 - COM` | `Pendiente` |
| `CU-COM-02` | Registrar pago a proveedor | `CU` | `SUPERVISOR` / `SUPERADMIN` | `04 - COM` | `Pendiente` |
| `CU-COM-03` | Anular compra | `CU` | `SUPERVISOR` / `SUPERADMIN` | `04 - COM` | `Pendiente` |
| `CRUD-COM-01` | ABM de proveedores | `CRUD` | `SUPERVISOR` | `04 - COM` | `Pendiente` |

### Stock y Catálogo (`STK`)
| ID | Operación | Tipo | Actor / Permiso clave | Archivo | Estado |
| --- | --- | --- | --- | --- | --- |
| `CU-STK-01` | Registrar merma o ajuste de stock | `CU` | `SUPERVISOR` | `05 - STK` | `Pendiente` |
| `CU-STK-02` | Actualizar precios (compra / venta) | `CU` | `SUPERVISOR` | `05 - STK` | `Pendiente` |
| `CRUD-STK-01` | ABM de productos, códigos de barras y PLU | `CRUD` | `SUPERVISOR` | `05 - STK` | `Pendiente` |
| `CRUD-STK-02` | ABM de categorías y rubros | `CRUD` | `SUPERVISOR` | `05 - STK` | `Pendiente` |

### Promociones y Recargos (`PRO`)
| ID | Operación | Tipo | Actor / Permiso clave | Archivo | Estado |
| --- | --- | --- | --- | --- | --- |
| `CRUD-PRO-01` | ABM de promociones y combos | `CRUD` | `SUPERVISOR` / `SUPERADMIN` | `06 - PRO` | `Pendiente` |
| `CRUD-PRO-02` | ABM de medios de pago | `CRUD` | `SUPERADMIN` | `06 - PRO` | `Pendiente` |

### Contabilidad y Reportes (`CON`)
| ID            | Operación                                                                | Tipo   | Actor / Permiso clave | Archivo    | Estado                    |
| ------------- | ------------------------------------------------------------------------ | ------ | --------------------- | ---------- | ------------------------- |
| `CU-CON-01`   | Registrar asiento contable manual                                        | `CU`   | `SUPERADMIN`          | `07 - CON` | `implementado`            |
| `CRUD-CON-01` | ABM de plan de cuentas y cuentas automáticas                             | `CRUD` | `SUPERADMIN`          | `07 - CON` | `implementado`            |
| `CRUD-CON-02` | Configurar parámetros del local                                          | `CRUD` | `SUPERADMIN`          | `07 - CON` | `implementado`<br>sin log |
| `REP-CON-01`  | Reporte de ventas por rubro (liquidación terceros)                       | `REP`  | `SUPERADMIN`          | `07 - CON` | `Pendiente`               |
| `REP-CON-02`  | Reporte de reposición (stock bajo mínimo)                                | `REP`  | `SUPERVISOR`          | `07 - CON` | `Pendiente`               |
| `REP-CON-03`  | Reportes contables y de tesorería (balances, saldos, libro diario/mayor) | `REP`  | `SUPERADMIN`          | `07 - CON` | `Pendiente`               |
| `JOB-CON-01`  | Reconciliación diaria de cachés                                          | `JOB`  | Sistema (scheduler)   | `07 - CON` | `Pendiente`               |

### Seguridad y Sesiones (`SEG`)
| ID | Operación | Tipo | Actor / Permiso clave | Archivo | Estado |
| --- | --- | --- | --- | --- | --- |
| `CU-SEG-01` | Iniciar sesión (login) | `CU` | Usuario no autenticado | `08 - SEG` | `Pendiente` |
| `CU-SEG-02` | Renovar sesión (refresh) y cerrar sesión (logout) | `CU` | Usuario autenticado | `08 - SEG` | `Pendiente` |
| `CRUD-SEG-01` | ABM de usuarios y revocación de sesiones | `CRUD` | `SUPERADMIN` | `08 - SEG` | `Pendiente` |
| `CRUD-SEG-02` | Gestión de roles y permisos | `CRUD` | `SUPERADMIN` | `08 - SEG` | `Pendiente` |

---

## 4. Matriz de trazabilidad (`RN` -> Operaciones)

> Total de reglas mapeadas: **69** (`0` huérfanas).

### 4.1 Cajas y Tesorería (`CAJ`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-CAJ-01` | Máximo 1 sesión abierta por caja | `BD + APP` | `CU-CAJ-01` | Índice único parcial + test `409` |
| `RN-CAJ-02` | Todo movimiento en fondo de caja exige sesión abierta | `APP` | `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`, `CU-FIA-01`, `CU-COM-02`, `CU-CAJ-03` | Test `409` sin sesión abierta |
| `RN-CAJ-03` | Cálculo de efectivo esperado y asiento `DIFERENCIA_CAJA` | `APP` | `CU-CAJ-02` | Tests exacto, faltante y sobrante |
| `RN-CAJ-04` | Coherencia de estado y montos no negativos en sesión | `BD` | `CU-CAJ-01`, `CU-CAJ-02` | `CHECK` en `sesiones_caja` |
| `RN-CAJ-05` | Cuenta de fondo propia y exclusiva por caja | `BD` | `CRUD-CAJ-01` | `UNIQUE (cuenta_fondo_id)` |
| `RN-CAJ-06` | Extremos válidos, `monto > 0` y origen != destino | `BD` | `CU-CAJ-03` | `CHECK` en `movimientos_fondo` |
| `RN-CAJ-07` | Contrapartida contable obligatoria solo en extremos externos | `BD` | `CU-CAJ-03` | `CHECK` en `movimientos_fondo` |
| `RN-CAJ-08` | Precarga y coherencia de `monto_inicial` con `saldo_actual` | `APP` | `CU-CAJ-01` | Test `422` si difiere sin ajuste |
| `RN-CAJ-09` | Fondos en efectivo no pueden quedar negativos | `APP` | `CU-CAJ-03`, `CU-VEN-02`, `CU-VEN-03`, `CU-COM-02` | Test `409` por saldo insuficiente |

### 4.2 Ventas, Pagos y Devoluciones (`VEN`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-VEN-01` | Suma de pagos igual al total y `monto_base` igual a subtotal | `APP` | `CU-VEN-01` | Test `422` por descuadre |
| `RN-VEN-02` | Pago con `usa_fondo_caja` impacta en fondo de la sesión activa | `APP` | `CU-VEN-01` | Test de integración de saldo |
| `RN-VEN-03` | Reglas y efectos atómicos de anulación de venta | `BD + APP` | `CU-VEN-02` | `CHECK` en `ventas` + tests `409` y `403` |
| `RN-VEN-04` | Requisitos, topes y monto prorrateado de devolución | `APP` | `CU-VEN-03` | Tests de exceso, parciales y `422` |
| `RN-VEN-05` | Medio de reintegro y no reversión de CMV si vuelve dañado | `APP` | `CU-VEN-03` | Tests efectivo, cta. cte. y dañado |
| `RN-VEN-06` | Matemática del ticket (ítems y cabecera) | `BD + APP` | `CU-VEN-01` | `CHECK` por fila + tests de redondeo |
| `RN-VEN-07` | Requisitos y restricciones de ítems libres | `BD + APP` | `CU-VEN-01` | `CHECK` en `venta_items` + test |
| `RN-VEN-08` | Snapshot de `rubro_id` y `costo_unitario` en ítem | `APP` | `CU-VEN-01`, `REP-CON-01` | Test tras cambio posterior de costo/rubro |
| `RN-VEN-09` | Prioridad de `precio_especial` sobre cálculo estándar | `BD + APP` | `CU-VEN-01`, `CRUD-STK-01` | `CHECK (> 0)` + test de pack |
| `RN-VEN-10` | Enteros para `UNIDAD`; hasta 3 decimales para `KG`/`LITRO` | `APP` | `CU-VEN-01` | Test `422` por decimal en unidad |
| `RN-VEN-11` | Venta ligada a sesión abierta y persistencia atómica | `APP` | `CU-VEN-01` | Test de rollback ante fallo interno |
| `RN-VEN-12` | Anulación de venta en efectivo de una sesión ya cerrada | `APP` | `CU-VEN-02` | Test `409` y imputación a fondo alternativo |

### 4.3 Promociones y Recargos (`PRO`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-PRO-01` | Vigencia de promociones en zona horaria del local | `APP` | `CU-VEN-01` | Test en borde horario (UTC vs local) |
| `RN-PRO-02` | Medio de pago sin recargo y descuento simultáneos | `BD` | `CRUD-PRO-02` | `CHECK` en `medios_pago` |
| `RN-PRO-03` | Promociones no acumulables; gana mayor ahorro | `APP` | `CU-VEN-01` | Test de competencia de promos |
| `RN-PRO-04` | Coherencia de campos según tipo de promoción | `BD + APP` | `CRUD-PRO-01` | `CHECK` en `promociones` + test `COMBO` |
| `RN-PRO-05` | Alcance excluyente (producto, categoría o rubro) | `BD` | `CRUD-PRO-01` | `CHECK` en `promociones` |
| `RN-PRO-06` | Cálculo de recargo/descuento sobre `monto_base` | `BD + APP` | `CU-VEN-01` | `CHECK` en `venta_pagos` + test |
| `RN-PRO-07` | Recargo/descuento sugerido; quitarlo exige permiso | `APP` | `CU-VEN-01` | Test `403` sin permiso |

### 4.4 Clientes y Cuenta Corriente (`FIA`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-FIA-01` | Pago en cuenta corriente exige `cliente_id` activo | `APP` | `CU-VEN-01` | Test rechazo sin cliente / inactivo |
| `RN-FIA-02` | Control de `saldo + monto <= limite_credito` | `APP` | `CU-VEN-01` | Test rechazo por límite excedido |
| `RN-FIA-03` | Cobro `monto > 0`; se permite saldo a favor | `BD + APP` | `CU-FIA-01` | `CHECK (> 0)` + test saldo negativo |
| `RN-FIA-04` | Cobro en efectivo exige sesión abierta; otros no | `APP` | `CU-FIA-01` | Tests efectivo y transferencia |
| `RN-FIA-05` | Límite inicial desde config, `>= 0` y DNI único | `BD + APP` | `CRUD-FIA-01`, `CRUD-CON-02` | `CHECK`, `UNIQUE (dni)` + test |
| `RN-FIA-06` | `clientes.saldo` atómico; no desactivar con saldo != 0 | `APP` | `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`, `CU-FIA-01`, `CRUD-FIA-01` | Test `409` al desactivar |
| `RN-FIA-07` | Inmutabilidad de cobros, pagos a proveedor y mov. de fondo | `BD + APP` | `CU-FIA-01`, `CU-COM-02`, `CU-CAJ-03` | Bloqueo de `UPDATE`/`DELETE` |

### 4.5 Stock y Catálogo (`STK`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-STK-01` | Bloqueo por stock insuficiente si no se permite negativo | `APP` | `CU-VEN-01`, `CU-COM-03`, `CU-STK-01` | Tests con flag `true` y `false` |
| `RN-STK-02` | Producto devuelto dañado no crea movimiento de stock | `APP` | `CU-VEN-03` | Test `reingresa_stock = false` |
| `RN-STK-03` | Historial de precios, no negatividad y efecto de compras | `BD + APP` | `CU-STK-02`, `CU-COM-01`, `CU-COM-03` | `CHECK (>= 0)` + test historial |
| `RN-STK-04` | Inmutabilidad de `movimientos_stock` y actualización de caché | `BD + APP` | `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`, `CU-COM-01`, `CU-COM-03`, `CU-STK-01` | Trigger de inmutabilidad |
| `RN-STK-05` | Cantidad siempre positiva; dirección según tipo | `BD` | Mismos que `RN-STK-04` | `CHECK` en `movimientos_stock` |
| `RN-STK-06` | `MERMA` y `AJUSTE` exigen `motivo` | `BD` | `CU-STK-01` | `CHECK` en `movimientos_stock` |
| `RN-STK-07` | Máximo 1 movimiento por tipo y documento de origen | `BD` | `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`, `CU-COM-01`, `CU-COM-03` | Índices únicos + `CHECK` |
| `RN-STK-08` | Sin movimiento si `controla_stock = false` o ítem libre | `APP` | `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`, `CU-COM-01`, `CU-COM-03` | Test de integración |
| `RN-STK-09` | `plu` y `codigo` únicos; `unidades_por_bulto > 0` | `BD` | `CRUD-STK-01` | `UNIQUE` y `CHECK` |
| `RN-STK-10` | Alerta en reposición si `stock_actual <= stock_minimo` | `APP` | `CU-VEN-01`, `REP-CON-02` | Test no bloquea venta y aparece en reporte |

### 4.6 Proveedores y Compras (`COM`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-COM-01` | `nro_comprobante` único por proveedor si `CONFIRMADA` | `BD + APP` | `CU-COM-01`, `CU-COM-03` | Índice único parcial + test recarga tras anular |
| `RN-COM-02` | `estado_pago` automático y prohibición de sobrepago | `APP` | `CU-COM-01`, `CU-COM-02` | Tests `PENDIENTE`/`PARCIAL`/`PAGADO` y rechazo |
| `RN-COM-03` | Cálculo por bulto/total y confirmación atómica de compra | `BD + APP` | `CU-COM-01` | `CHECK` por ítem + test rollback |
| `RN-COM-04` | Anulación solo si `estado_pago = PENDIENTE` y stock suficiente | `BD + APP` | `CU-COM-03` | Tests `409` con pago parcial y sin stock |
| `RN-COM-05` | Pago en efectivo exige sesión abierta; otros fondos no | `APP` | `CU-COM-02` | Tests caja vs banco/caja fuerte |
| `RN-COM-06` | No cargar compras a proveedores inactivos | `APP` | `CU-COM-01` | Test `422` |
| `RN-COM-07` | No desactivar proveedor/fondo con saldo != 0 ni caja abierta | `APP` | `CRUD-COM-01`, `CRUD-CAJ-01` | Tests `409` |

### 4.7 Contabilidad (`CON`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-CON-01` | Mínimo 2 líneas y `SUM(debe) = SUM(haber)` | `BD + APP` | Todos los `CU` que generan asiento + `CU-CON-01` | `CONSTRAINT TRIGGER` diferido + test |
| `RN-CON-02` | Inmutabilidad de asientos/líneas; reversa por contra-asiento | `BD` | `CU-VEN-02`, `CU-COM-03` y transversal | Trigger de inmutabilidad |
| `RN-CON-03` | Solo imputables activas reciben líneas; jerarquía válida | `BD + APP` | `CU-CON-01`, `CRUD-CON-01` y transversal | Trigger + tests `422`/`409` |
| `RN-CON-04` | Línea con `debe > 0` o `haber > 0`, nunca ambos ni cero | `BD` | Todos los `CU` que generan asiento + `CU-CON-01` | `CHECK` en `lineas_asiento` |
| `RN-CON-05` | Máximo 1 documento de origen por asiento (`0` en manuales) | `BD` | Todos los `CU` que generan asiento + `CU-CON-01` | `CHECK` en `asientos_contables` |
| `RN-CON-06` | Un asiento solo se revierte una vez (inverso exacto) | `BD + APP` | `CU-VEN-02`, `CU-COM-03` | `UNIQUE (reversa_asiento_id)` + test |
| `RN-CON-07` | Resolución por `cuentas_automaticas` obligatorias y activas | `APP` | Todos los `CU` automáticos + `CRUD-CON-01` | Test `500` sin config y `409` al desactivar |
| `RN-CON-08` | Relación 1 a 1 de cuenta de fondo con cuenta `ACTIVO` imputable | `BD + APP` | `CRUD-CAJ-01` | `UNIQUE` + validación de tipo en `APP` |
| `RN-CON-09` | Asiento de CMV solo cuando el monto total `> 0` | `APP` | `CU-VEN-01` | Tests con CMV `> 0` y CMV `= 0` (ítem libre) |
| `RN-CON-10` | Reconciliación diaria de cachés sin autocorrección | `APP` | `JOB-CON-01` | Test del job ante desvío simulado |

### 4.8 Seguridad, Sesiones e Idempotencia (`SEG`)
| Regla | Referencia corta | Capa | Dónde se aplica | Verificación (BD / Test) |
| --- | --- | --- | --- | --- |
| `RN-SEG-01` | Autorización por permiso `recurso:accion` | `APP` | Transversal (todos los `CU`, `CRUD`, `REP`) | Tests de seguridad `403` |
| `RN-SEG-02` | Auditoría con `usuario_id` (y motivo/fecha en anulaciones) | `BD + APP` | Transversal (todas las escrituras) | `NOT NULL` + test |
| `RN-SEG-03` | Usuario inactivo no opera; baja revoca sesiones | `APP` | `CU-SEG-01`, `CU-SEG-02`, `CRUD-SEG-01` y transversal | Test `401` tras desactivación |
| `RN-SEG-04` | Baja lógica en entidades maestras con historial | `BD + APP` | Todos los `CRUD` maestros | Claves foráneas sin `ON DELETE CASCADE` |
| `RN-SEG-05` | Email único case-insensitive | `BD` | `CRUD-SEG-01` | `UNIQUE (lower(email))` o `citext` |
| `RN-SEG-06` | Refresh tokens hasheados, rotación y detección de reuso | `BD + APP` | `CU-SEG-01`, `CU-SEG-02` | Test `401` y revocación masiva por reuso |
| `RN-SEG-07` | Idempotencia por `idempotency_key` (UUID) | `BD + APP` | `CU-VEN-01`, `CU-VEN-03`, `CU-FIA-01`, `CU-COM-01`, `CU-COM-02`, `CU-CAJ-03` | `UNIQUE (idempotency_key)` + test reintento |

---

## 5. Chequeo de cobertura del alcance (v1)

Validación contra la sección *Incluido* de `01 - Contexto y Alcance.md`:

- [x] **Mostrador (POS):** `CU-VEN-01`, `CU-VEN-02`, `CU-VEN-03`
- [x] **Promociones y pagos:** `CRUD-PRO-01`, `CRUD-PRO-02`, `CU-VEN-01`
- [x] **Clientes y fiados:** `CRUD-FIA-01`, `CU-FIA-01`, `CU-VEN-01`
- [x] **Compras y proveedores:** `CRUD-COM-01`, `CU-COM-01`, `CU-COM-02`, `CU-COM-03`
- [x] **Stock y precios:** `CRUD-STK-01`, `CRUD-STK-02`, `CU-STK-01`, `CU-STK-02`, `REP-CON-02`
- [x] **Caja, tesorería y contabilidad:** `CRUD-CAJ-01`, `CU-CAJ-01`, `CU-CAJ-02`, `CU-CAJ-03`, `CRUD-CON-01`, `CRUD-CON-02`, `CU-CON-01`, `REP-CON-01`, `REP-CON-03`, `JOB-CON-01`
- [x] **Usuarios y seguridad:** `CU-SEG-01`, `CU-SEG-02`, `CRUD-SEG-01`, `CRUD-SEG-02`

*(Nota: los `[x]` indican cobertura a nivel de planificación en este índice; el avance real de redacción y código se sigue en la columna `Estado` de la sección 3.)*