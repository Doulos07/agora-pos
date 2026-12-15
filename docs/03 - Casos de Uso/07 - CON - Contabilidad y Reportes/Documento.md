# 07 - CON - Contabilidad y Reportes

- **Proyecto:** Supermarket
- **Módulo:** Contabilidad y Reportes (`CON`)
- **Versión del documento:** v1.0
- **Estado:** Borrador
- **Última actualización:** 2026-12-15
- **Documentos base:** `01 - Contexto y Alcance.md` (v1.1) · `02 - Reglas de Negocio.md` (v1.2) · `00 - Indice y Matriz de Trazabilidad.md` (v1.0)

> **Nota sobre actores:** En los casos de uso se utilizan los nombres de rol definidos en `01 - Contexto y Alcance.md` (`VENDEDOR`, `SUPERVISOR`, `SUPERADMIN`). En la práctica, cualquier usuario que posea el permiso `recurso:accion` correspondiente puede ejecutar la operación (`RN-SEG-01`).


```mermaid
flowchart LR
    SA(["SuperAdmin"])
    SUP(["Supervisor"])
    TD(["Tiempo Día"])

    subgraph CON ["Módulo CON - Contabilidad y Reportes"]
        CU1(["CU-CON-01: Registrar asiento contable manual"])
        CRUD1(["CRUD-CON-01: Gestionar plan de cuentas y ctas. automáticas"])
        CRUD2(["CRUD-CON-02: Configurar parámetros del local"])
        REP1(["REP-CON-01: Reporte de ventas por rubro"])
        REP3(["REP-CON-03: Reportes contables y de tesorería"])
        REP2(["REP-CON-02: Reporte de reposición"])
        JOB1(["JOB-CON-01: Reconciliación diaria de caché"])
    end

    SA --> CU1
    SA --> CRUD1
    SA --> CRUD2
    SA --> REP1
    SA --> REP3
    SUP --> REP2
    TD --> JOB1
```

---

## CU-CON-01: Registrar asiento contable manual

| **Nombre del CU** | CU-CON-01: Registrar asiento contable manual |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERADMIN` (o cualquier usuario con permiso `contabilidad:crear_asiento`) carga manualmente un asiento contable de partida doble sin documento de origen (por ejemplo, asientos de apertura de saldos o ajustes contables extraordinarios), validando el equilibrio entre debe y haber antes de registrarlo. |
| **Actores** | `SUPERADMIN` (o cualquier rol con permiso `contabilidad:crear_asiento`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para registrar asientos manuales `[RN-SEG-01]`.<br><br>Deben existir al menos dos cuentas contables imputables y activas en el plan de cuentas `[RN-CON-03]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Registrar asiento manual". | Paso 2: El sistema solicita la descripción del asiento y habilita la carga de líneas (cuenta contable imputable activa, importe en `debe` o en `haber`). |
| Paso 3: El actor ingresa la descripción, carga las líneas del asiento y confirma el registro. | Paso 4: El sistema valida que la descripción esté completa, que existan al menos 2 líneas `[RN-CON-01]`, que cada línea tenga `debe > 0` o `haber > 0` de forma excluyente `[RN-CON-04]`, que todas las cuentas existan, estén activas y sean imputables `[RN-CON-03]`, y que `SUM(debe) = SUM(haber)` `[RN-CON-01]`.<br><br>Paso 5: En una única transacción, el sistema registra la cabecera del asiento sin documento de origen `[RN-CON-05]` auditada con usuario y fecha/hora `[RN-SEG-02]`, y persiste sus líneas inmutables `[RN-CON-02]`.<br><br>Paso 6: El sistema informa que el asiento fue registrado correctamente y muestra su comprobante. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela la operación antes de confirmar, el sistema no registra cambios y finaliza el caso de uso.<br><br>**Paso 4a – Datos o líneas inválidas `[RN-CON-01, RN-CON-03, RN-CON-04]`:** Si falta la descripción, hay menos de 2 líneas, alguna línea tiene ambos importes en cero o mayores a cero, o alguna cuenta no es imputable o está inactiva, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 4b – Asiento desbalanceado `[RN-CON-01]`:** Si la suma del `debe` difiere de la suma del `haber`, el sistema informa la diferencia, rechaza el guardado y vuelve al Paso 2.<br><br>**Paso 5a – Error al persistir `[RN-CON-01]`:** Si ocurre un fallo durante el guardado, el sistema revierte toda la transacción (rollback), informa el error y finaliza el caso de uso. |
| **Postcondición** | Quedó registrado el asiento contable y sus líneas de forma inmutable `[RN-CON-02]`, equilibrado en partida doble `[RN-CON-01]`, auditado con el usuario y la fecha/hora de creación `[RN-SEG-02]` y sin vínculo a documentos operativos `[RN-CON-05]`. |

---

## CRUD-CON-01: Gestionar plan de cuentas y cuentas automáticas

| **Nombre del CU** | CRUD-CON-01: Gestionar plan de cuentas y cuentas automáticas |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERADMIN` (o cualquier usuario con permisos del módulo contable) administra el árbol jerárquico del plan de cuentas (`cuentas_contables`) y asigna las cuentas imputables activas a los 9 conceptos obligatorios de `cuentas_automaticas`. |
| **Actores** | `SUPERADMIN` (o cualquier rol con permisos `contabilidad:leer`, `contabilidad:crear`, `contabilidad:editar`, `contabilidad:desactivar`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con el permiso correspondiente a la acción solicitada `[RN-SEG-01]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Plan de cuentas y cuentas automáticas". | Paso 2: El sistema muestra el árbol jerárquico del plan de cuentas (con filtros opcionales por `tipo`, `imputable` y `activo`) y la tabla de los 9 conceptos obligatorios de `cuentas_automaticas` (`VENTAS`, `MERCADERIAS`, `DEUDORES`, `PROVEEDORES`, `AJUSTES_STOCK`, `CMV`, `DIFERENCIA_CAJA`, `DESCUENTOS_OTORGADOS`, `RECARGOS_FINANCIEROS`) `[RN-CON-07]`. |
| Paso 3: El actor selecciona "Crear cuenta", completa `codigo`, `nombre`, `tipo`, `imputable` y `padre_id` (opcional) y confirma. | Paso 4: El sistema valida que `codigo` y `nombre` sean únicos y, si se indicó `padre_id`, que la cuenta padre exista, esté activa, tenga `imputable = false` y coincida en `tipo` `[RN-CON-03]`.<br><br>Paso 5: El sistema registra la nueva cuenta contable con `activo = true` auditada con `usuario_id` y fecha/hora `[RN-SEG-02]` e informa el alta exitosa. |
| **Curso alterno** | **Paso 3a – Editar cuenta existente (`contabilidad:editar`):** Si el actor modifica `codigo`, `nombre`, `imputable` o `padre_id`, el sistema valida que no se cambie `tipo` si tiene hijas o líneas registradas, que no pase `imputable` de `true` a `false` si ya tiene líneas en `lineas_asiento` `[RN-CON-03]` y guarda los cambios auditados `[RN-SEG-02]`.<br><br>**Paso 3b – Desactivar cuenta (`contabilidad:desactivar`):** Si el actor solicita la baja de una cuenta, el sistema verifica que no esté asignada en `cuentas_automaticas` `[RN-CON-07]`, no esté vinculada a una `cuenta_fondo` activa `[RN-CON-08]` y no tenga cuentas hijas activas; aplica baja lógica (`activo = false`) sin borrado físico `[RN-SEG-04]`. Si incumple alguna condición, rechaza la operación.<br><br>**Paso 3c – Reactivar cuenta (`contabilidad:editar`):** Si el actor reactiva una cuenta inactiva, el sistema verifica que su cuenta padre (en caso de tener) esté activa `[RN-CON-03]` y actualiza `activo = true`.<br><br>**Paso 3d – Asignar o actualizar cuenta automática (`contabilidad:editar`):** Si el actor selecciona uno de los 9 conceptos obligatorios y asigna una `cuenta_contable_id`, el sistema verifica que la cuenta exista, esté activa y tenga `imputable = true` `[RN-CON-03, RN-CON-07]`, y actualiza la asignación sin alterar asientos históricos ya emitidos `[RN-CON-02]`.<br><br>**Paso 4a – Datos o jerarquía inválidos `[RN-CON-03, RN-CON-07, RN-CON-08]`:** Si el código/nombre está duplicado, la cuenta padre no es agrupadora o difiere en tipo, o la cuenta destino no es imputable/activa, el sistema informa el error y vuelve al Paso 2. |
| **Postcondición** | Quedó actualizado el plan de cuentas o la configuración de cuentas automáticas respetando la jerarquía contable `[RN-CON-03]`, la integridad de los conceptos obligatorios `[RN-CON-07]` y la auditoría de usuario `[RN-SEG-02]`. |

---

## CRUD-CON-02: Configurar parámetros del local

| **Nombre del CU** | CRUD-CON-02: Configurar parámetros del local |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERADMIN` (o cualquier usuario con permiso `configuracion:editar`) consulta y actualiza los parámetros generales de operación del local (`nombre_local`, `limite_credito_default`, `permite_stock_negativo` y `zona_horaria`) sobre el registro único de configuración. |
| **Actores** | `SUPERADMIN` (o cualquier rol con permisos `configuracion:leer` y `configuracion:editar`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para consultar y modificar la configuración del local `[RN-SEG-01]`.<br><br>Debe existir el registro único de configuración del local (`id = 1`). |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Configuración del local". | Paso 2: El sistema obtiene y muestra los parámetros vigentes (`nombre_local`, `limite_credito_default`, `permite_stock_negativo`, `zona_horaria`). |
| Paso 3: El actor modifica los valores deseados y confirma los cambios. | Paso 4: El sistema valida que `nombre_local` no esté vacío, que `limite_credito_default >= 0` `[RN-FIA-05]` y que `zona_horaria` corresponda a un identificador IANA válido (ej. `America/Argentina/Buenos_Aires`) `[RN-PRO-01]`.<br><br>Paso 5: El sistema actualiza el registro de configuración auditando `usuario_id` y fecha/hora de modificación `[RN-SEG-02]`.<br><br>Paso 6: El sistema informa que los parámetros del local fueron actualizados correctamente. |
| **Curso alterno** | **Paso 3a – Consulta de solo lectura / Cancelación:** Si el actor solo visualiza los parámetros o cancela antes de confirmar, el sistema no registra cambios y finaliza el caso de uso.<br><br>**Paso 4a – Parámetros inválidos `[RN-FIA-05, RN-PRO-01]`:** Si `nombre_local` está vacío, `limite_credito_default` es menor a `0` o `zona_horaria` no es un identificador IANA válido, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 5a – Error al persistir:** Si ocurre un fallo durante el guardado, el sistema revierte la transacción, informa el error y finaliza el caso de uso. |
| **Postcondición** | Quedaron actualizados los parámetros operativos del local auditados con el usuario y la fecha/hora de modificación `[RN-SEG-02]`, aplicándose `limite_credito_default` a los nuevos clientes `[RN-FIA-05]`, `permite_stock_negativo` al control de inventario `[RN-STK-01]` y `zona_horaria` al cálculo de vigencias y cortes diarios `[RN-PRO-01]`. |

---

## REP-CON-01: Reporte de ventas por rubro (liquidación terceros)

| **Nombre del CU** | REP-CON-01: Reporte de ventas por rubro (liquidación terceros) |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERADMIN` (o cualquier usuario con permiso `reportes:liquidacion_rubros`) consulta el consolidado de unidades vendidas e importes por rubro en un rango de fechas para realizar la liquidación a terceros. |
| **Actores** | `SUPERADMIN` (o cualquier rol con permiso `reportes:liquidacion_rubros`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para consultar reportes de liquidación por rubro `[RN-SEG-01]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Reporte de ventas por rubro". | Paso 2: El sistema solicita el rango de fechas (`desde`, `hasta`) y ofrece un filtro opcional por `rubro_id`. |
| Paso 3: El actor ingresa los filtros y solicita generar el reporte. | Paso 4: El sistema valida que `desde <= hasta`, convierte los límites del período según `configuracion_local.zona_horaria` y calcula las unidades vendidas e importes agrupando por el `rubro_id` guardado como *snapshot* en cada `venta_item` de ventas `CONFIRMADA`, descontando las devoluciones del período `[RN-VEN-08]`.<br><br>Paso 5: El sistema presenta el detalle y los totales liquidables por rubro. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela antes de consultar, el sistema finaliza el caso de uso.<br><br>**Paso 4a – Rango de fechas inválido:** Si `desde` es posterior a `hasta` o faltan fechas obligatorias, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 4b – Sin movimientos en el período:** Si no existen ventas confirmadas para los filtros seleccionados, el sistema informa que no hay resultados para el período y finaliza el caso de uso. |
| **Postcondición** | Quedó visualizado el reporte de ventas y devoluciones agrupado por el rubro histórico registrado en cada ítem `[RN-VEN-08]`, sin modificar registros operativos ni contables del sistema. |

---

## REP-CON-02: Reporte de reposición (stock bajo mínimo)

| **Nombre del CU** | REP-CON-02: Reporte de reposición (stock bajo mínimo) |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERVISOR` (o cualquier usuario con permiso `reportes:reposicion`) consulta el listado de productos activos cuyo stock actual alcanzó o cayó por debajo de su stock mínimo para planificar la reposición de mercadería. |
| **Actores** | `SUPERVISOR` (o cualquier rol con permiso `reportes:reposicion`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para consultar el reporte de reposición `[RN-SEG-01]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Reporte de reposición". | Paso 2: El sistema habilita filtros opcionales por `rubro_id`, `categoria_id` o `proveedor_id`. |
| Paso 3: El actor selecciona los filtros deseados (o consulta todos) y ejecuta la búsqueda. | Paso 4: El sistema consulta los productos activos con `controla_stock = true` que cumplan `stock_actual <= stock_minimo` `[RN-STK-10]` y calcula la diferencia a reponer junto con su último costo de compra (`precio_compra`).<br><br>Paso 5: El sistema muestra el listado de productos a reponer con código/PLU, nombre, `stock_actual`, `stock_minimo`, diferencia a reponer y costo de referencia. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela la consulta, el sistema finaliza el caso de uso.<br><br>**Paso 4a – Sin productos bajo mínimo:** Si ningún producto activo cumple `stock_actual <= stock_minimo` para los filtros aplicados, el sistema informa que no existen faltantes de reposición y finaliza el caso de uso. |
| **Postcondición** | Quedó consultado el listado actualizado de productos con alerta de reposición `[RN-STK-10]`, sin alterar el stock ni los precios del catálogo. |

---

## REP-CON-03: Reportes contables y de tesorería

| **Nombre del CU** | REP-CON-03: Reportes contables y de tesorería |
| --- | --- |
| **Descripción** | Este caso de uso describe el evento en el que un `SUPERADMIN` (o cualquier usuario con permiso `contabilidad:leer`) consulta los libros contables y el estado de tesorería (`Libro Diario`, `Libro Mayor`, `Balance de Sumas y Saldos` y `Estado de Cuentas de Fondo`) para controlar los movimientos y saldos del local. |
| **Actores** | `SUPERADMIN` (o cualquier rol con permiso `contabilidad:leer`). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso de lectura contable `[RN-SEG-01]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Reportes contables y de tesorería" y elige la vista deseada (`Libro Diario`, `Libro Mayor`, `Balance de Sumas y Saldos` o `Estado de Cuentas de Fondo`). | Paso 2: Según la vista elegida, el sistema solicita el rango de fechas (`desde`, `hasta`) y los filtros específicos (`cuenta_contable_id` para Libro Mayor o `cuenta_fondo_id` opcional para tesorería). |
| Paso 3: El actor completa los filtros y confirma la consulta. | Paso 4: El sistema valida los parámetros y consulta los asientos inmutables, sus líneas debe/haber y los saldos/movimientos de fondos verificando el equilibrio contable `[RN-CON-01, RN-CON-02, RN-CON-04]`.<br><br>Paso 5: El sistema muestra el reporte seleccionado con sus movimientos, subtotales y saldos acumulados. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela antes de generar la vista, el sistema finaliza el caso de uso.<br><br>**Paso 4a – Filtros inválidos:** Si `desde > hasta` o falta `cuenta_contable_id` obligatoria al solicitar el Libro Mayor, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 4b – Sin registros en el rango:** Si no existen asientos o movimientos para los filtros indicados, el sistema informa que no se encontraron registros y finaliza el caso de uso. |
| **Postcondición** | Quedó visualizado el reporte contable o de tesorería solicitado en modo de solo lectura, preservando la inmutabilidad de los asientos y saldos `[RN-CON-02]`. |

---

## JOB-CON-01: Reconciliación diaria de cachés

| **Nombre del CU**                                                             | JOB-CON-01: Reconciliación diaria de cachés                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| ----------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Descripción**                                                               | Este caso de uso describe el evento en el que el `Sistema (Scheduler)` ejecuta automáticamente de forma diaria la verificación de consistencia entre los saldos/stocks almacenados en caché y los registros históricos inmutables de contabilidad, inventario, clientes y proveedores.                                                                                                                                                                                                                                                                             |
| **Actores**                                                                   | `Sistema (Scheduler)` (proceso automático programado).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| **Precondiciones**                                                            | El planificador automático (`@Scheduled`) se encuentra activo y alcanzó la hora de ejecución diaria fuera del horario comercial (ej. 03:00 según `configuracion_local.zona_horaria`).                                                                                                                                                                                                                                                                                                                                                                              |
| **Curso normal:**                                                             |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| **Acciones del Actor**                                                        | **Acciones del Sistema**                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| Paso 1: El planificador dispara la tarea programada de reconciliación diaria. | Paso 2: El sistema calcula los valores derivados de sus registros históricos inmutables y los contrasta contra los 4 cachés del sistema (`cuentas_fondo.saldo_actual`, `productos.stock_actual`, `clientes.saldo` y `proveedores.saldo`) `[RN-CON-10]`.<br><br>Paso 3: El sistema verifica que los 4 valores en caché coincidan exactamente con sus sumatorias históricas.<br><br>Paso 4: El sistema registra la conformidad de la auditoría en el log del sistema.                                                                                                |
| **Curso alterno**                                                             | **Paso 3a – Desvío detectado entre caché e historial `[RN-CON-10]`:** Si uno o más cachés difieren de lo derivado de sus movimientos o asientos, el sistema registra una alerta crítica para el `SUPERADMIN` detallando entidad, identificador, valor en caché y valor calculado **sin autocorregir** ningún dato, y finaliza el caso de uso.<br><br>**Paso 2a – Error técnico durante la consulta:** Si ocurre un fallo de conexión o consulta en base de datos, el sistema registra el error en el log de auditoría y finaliza el caso de uso sin alterar datos. |
| **Postcondición**                                                             | Quedó auditada la consistencia de todos los saldos y stocks en caché contra sus movimientos históricos `[RN-CON-10]`, dejando registrada la conformidad o las alertas críticas de desvío correspondientes.                                                                                                                                                                                                                                                                                                                                                         |