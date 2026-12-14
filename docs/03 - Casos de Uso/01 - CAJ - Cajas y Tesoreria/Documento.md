# 01 - CAJ - Cajas y Tesorería

- **Proyecto:** Supermarket
- **Módulo:** Cajas y Tesorería (`CAJ`)
- **Versión del documento:** v1.0
- **Estado:** Borrador
- **Última actualización:** 2026-12-14
- **Documentos base:** `01 - Contexto y Alcance.md` (v1.1) · `02 - Reglas de Negocio.md` (v1.2) · `00 - Indice y Matriz de Trazabilidad.md` (v1.0)

> **Nota sobre actores:** En los casos de uso se utilizan los nombres de rol definidos en `01 - Contexto y Alcance.md` (`VENDEDOR`, `SUPERVISOR`, `SUPERADMIN`). En la práctica, cualquier usuario que posea el permiso `recurso:accion` correspondiente puede ejecutar la operación (`RN-SEG-01`).

---

## CU-CAJ-01: Abrir sesión de caja

| **Nombre del CU** | CU-CAJ-01: Abrir sesión de caja |
| --- | --- |
| **Descripción** | Este caso de uso describe el proceso mediante el cual un usuario habilitado abre una sesión (turno) sobre una caja física registrando su monto inicial en efectivo. |
| **Actores** | `VENDEDOR` (o cualquier rol con permiso de apertura de caja). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para abrir caja `[RN-SEG-01]`.<br><br>Debe existir al menos una caja física activa con su cuenta de fondo asignada `[RN-CAJ-05]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Abrir sesión de caja". | Paso 2: El sistema muestra las cajas físicas activas. |
| Paso 3: El actor selecciona la caja física que desea abrir. | Paso 4: El sistema verifica que la caja no tenga una sesión `ABIERTA` `[RN-CAJ-01]`.<br><br>Paso 5: El sistema muestra precargado el `saldo_actual` de la cuenta de fondo de la caja y solicita el monto inicial `[RN-CAJ-08]`. |
| Paso 6: El actor confirma (o ingresa) el monto inicial y confirma la apertura. | Paso 7: El sistema valida que el monto inicial sea mayor o igual a `0` `[RN-CAJ-04]` y coincida con el `saldo_actual` del fondo `[RN-CAJ-08]`.<br><br>Paso 8: El sistema registra la nueva sesión en estado `ABIERTA` con la caja, el monto inicial ingresado, el usuario y la fecha/hora actual `[RN-CAJ-04, RN-SEG-02]`.<br><br>Paso 9: El sistema informa que la sesión fue abierta correctamente. |
| **Curso alterno** | **Paso 4a – Caja ocupada `[RN-CAJ-01]`:** Si la caja ya tiene una sesión `ABIERTA`, el sistema informa el error y finaliza el caso de uso.<br><br>**Paso 6a – Cancelación:** Si el actor cancela la operación antes de confirmar, el sistema no registra cambios y finaliza el caso de uso.<br><br>**Paso 7a – Monto inicial inválido `[RN-CAJ-04]`:** Si el monto es menor a `0`, el sistema informa el error y vuelve al Paso 5.<br><br>**Paso 7b – Diferencia con el saldo actual `[RN-CAJ-08]`:** Si el monto ingresado no coincide con el `saldo_actual` de la cuenta de fondo, el sistema informa la diferencia, rechaza la apertura hasta que se registre el ajuste/diferencia correspondiente y vuelve al Paso 5. |
| **Postcondición** | **Éxito:** Queda registrada una sesión en estado `ABIERTA` asociada a la caja seleccionada con el monto inicial ingresado, lista para operar.<br><br>**Fallo / Cancelación:** No se crea ninguna sesión ni se modifican datos en el sistema. |

---

## CU-CAJ-02: Cerrar sesión de caja (arqueo)

| **Nombre del CU** | CU-CAJ-02: Cerrar sesión de caja (arqueo) |
| --- | --- |
| **Descripción** | Este caso de uso describe el proceso mediante el cual un usuario habilitado realiza el arqueo de efectivo y cierra una sesión de caja abierta. |
| **Actores** | `VENDEDOR` (o cualquier rol con permiso de cierre de caja). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para cerrar caja `[RN-SEG-01]`.<br><br>Debe existir una sesión de caja en estado `ABIERTA` `[RN-CAJ-01]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Cerrar sesión de caja" sobre la sesión abierta. | Paso 2: El sistema solicita ingresar el monto de efectivo declarado (sin mostrar el efectivo esperado). |
| Paso 3: El actor cuenta el efectivo físico, ingresa el monto declarado y confirma el cierre. | Paso 4: El sistema valida que el efectivo declarado sea mayor o igual a `0` `[RN-CAJ-04]` y calcula el efectivo esperado de la sesión `[RN-CAJ-03]`.<br><br>Paso 5: El sistema verifica que el efectivo declarado coincida con el efectivo esperado.<br><br>Paso 6: En una única transacción, el sistema cambia la sesión a estado `CERRADA` registrando efectivo declarado, efectivo esperado, usuario y fecha/hora de cierre `[RN-CAJ-04, RN-SEG-02]`.<br><br>Paso 7: El sistema informa que la sesión fue cerrada correctamente y muestra el resumen del arqueo. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela la operación antes de confirmar, el sistema mantiene la sesión `ABIERTA` sin registrar cambios y finaliza el caso de uso.<br><br>**Paso 4a – Efectivo declarado inválido `[RN-CAJ-04]`:** Si el monto es menor a `0`, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 5a – Arqueo negativo / faltante de caja `[RN-CAJ-03, RN-CON-01, RN-CON-04, RN-CON-07]`:** Si el efectivo declarado es menor al efectivo esperado, el sistema calcula el faltante, incluye en la transacción el asiento `DIFERENCIA_CAJA` (debe `DIFERENCIA_CAJA` / haber cuenta de fondo de la caja) y continúa en el Paso 6.<br><br>**Paso 5b – Arqueo positivo / sobrante de caja `[RN-CAJ-03, RN-CON-01, RN-CON-04, RN-CON-07]`:** Si el efectivo declarado es mayor al efectivo esperado, el sistema calcula el sobrante, incluye en la transacción el asiento `DIFERENCIA_CAJA` (debe cuenta de fondo de la caja / haber `DIFERENCIA_CAJA`) y continúa en el Paso 6.<br><br>**Paso 6a – Error al registrar el asiento `[RN-CAJ-03, RN-CON-07]`:** Si falla la generación o grabación del asiento de diferencia, el sistema revierte toda la transacción (rollback), informa el error y finaliza manteniendo la sesión `ABIERTA`. |
| **Postcondición** | **Éxito (sin diferencia):** La sesión queda en estado `CERRADA` (no puede reabrirse) con los valores del arqueo registrados. No se genera asiento contable.<br><br>**Éxito (con diferencia):** La sesión queda en estado `CERRADA` y se registra el asiento `DIFERENCIA_CAJA` vinculado a la sesión, reflejando el faltante o sobrante en el saldo de la cuenta de fondo.<br><br>**Fallo / Cancelación:** La sesión permanece `ABIERTA` y no se modifica ningún saldo ni asiento. |

---

## CU-CAJ-03: Registrar movimiento de fondo

| **Nombre del CU** | CU-CAJ-03: Registrar movimiento de fondo |
| --- | --- |
| **Descripción** | Este caso de uso describe el proceso mediante el cual un usuario habilitado registra una transferencia interna entre cuentas de fondo, o un ingreso/egreso de dinero con un extremo externo (aportes, retiros de socios, gastos menores o ingresos extra). |
| **Actores** | `SUPERADMIN` (o cualquier rol con permiso habilitado según el tipo de movimiento). |
| **Precondiciones** | El usuario debe estar autenticado, activo `[RN-SEG-03]` y contar con permiso para registrar el tipo de movimiento seleccionado `[RN-SEG-01]`.<br><br>Deben existir cuentas de fondo activas (y cuentas contables imputables activas para movimientos con extremo externo) `[RN-CON-03]`.<br><br>El cliente dispone de una clave de idempotencia (`idempotency_key`) única para la operación `[RN-SEG-07]`. |
| **Curso normal:** | |
| **Acciones del Actor** | **Acciones del Sistema** |
| Paso 1: El actor selecciona la opción "Registrar movimiento de fondo" y elige el tipo de movimiento (`TRANSFERENCIA_INTERNA`, `APORTE_SOCIO`, `RETIRO_SOCIO`, `GASTO_MENOR` o `INGRESO_EXTRA`). | Paso 2: Según el tipo elegido, el sistema habilita y solicita los campos correspondientes: cuenta de origen, cuenta de destino, cuenta contable de contrapartida, monto y descripción/observación `[RN-CAJ-06, RN-CAJ-07]`. |
| Paso 3: El actor completa los datos solicitados y confirma el registro. | Paso 4: El sistema verifica que la `idempotency_key` no haya sido procesada previamente `[RN-SEG-07]`.<br><br>Paso 5: El sistema valida que el monto sea mayor a `0`, que los extremos cumplan con el tipo seleccionado (y sean distintos si es transferencia interna) `[RN-CAJ-06]` y que la cuenta contable de contrapartida esté presente o ausente según corresponda (y sea imputable y activa si aplica) `[RN-CAJ-07, RN-CON-03]`.<br><br>Paso 6: Si el movimiento tiene origen en una cuenta de fondo de tipo efectivo (caja o caja fuerte), el sistema verifica que `saldo_actual >= monto` `[RN-CAJ-09]`.<br><br>Paso 7: En una única transacción, el sistema registra el movimiento de fondo auditado con usuario y fecha/hora `[RN-SEG-02]`, actualiza `saldo_actual` de la/s cuenta/s de fondo involucrada/s y genera el asiento contable vinculado al movimiento `[RN-CON-01, RN-CON-04, RN-CON-05]`.<br><br>Paso 8: El sistema informa que el movimiento fue registrado correctamente y muestra el comprobante/resumen. |
| **Curso alterno** | **Paso 3a – Cancelación:** Si el actor cancela la operación antes de confirmar, el sistema no registra cambios y finaliza el caso de uso.<br><br>**Paso 4a – Reintento duplicado `[RN-SEG-07]`:** Si la `idempotency_key` ya existe, el sistema no duplica el movimiento ni los saldos y devuelve el movimiento registrado originalmente.<br><br>**Paso 5a – Datos o cuentas inválidas `[RN-CAJ-06, RN-CAJ-07, RN-CON-03]`:** Si el monto es `<= 0`, faltan extremos requeridos, origen y destino coinciden, se incluye contrapartida en una transferencia interna o la cuenta contable no es imputable/activa, el sistema informa el error y vuelve al Paso 2.<br><br>**Paso 5b – Extremo asociado a una caja física `[RN-CAJ-02]`:** Si la cuenta de origen o destino corresponde a una caja registradora (`cajas.cuenta_fondo_id`), el sistema verifica que dicha caja tenga una sesión `ABIERTA`. Si la tiene, vincula la `sesion_caja_id` al movimiento y continúa en el Paso 6. Si no tiene sesión abierta, rechaza la operación indicando que se requiere abrir turno y finaliza el caso de uso.<br><br>**Paso 6a – Saldo insuficiente en efectivo `[RN-CAJ-09]`:** Si el egreso dejara con saldo negativo a una caja física o a la caja fuerte, el sistema informa el saldo disponible, rechaza la operación y vuelve al Paso 2.<br><br>**Paso 7a – Error al persistir o generar el asiento `[RN-CON-01]`:** Si ocurre cualquier fallo durante el guardado, el sistema revierte toda la transacción (rollback), informa el error y finaliza sin modificar saldos ni generar asientos. |
| **Postcondición** | **Éxito:** Queda registrado el movimiento de fondo de forma inmutable `[RN-FIA-07]` (no se edita ni anula; un error se corrige con un movimiento compensatorio), actualizado el `saldo_actual` de las cuentas de fondo afectadas y generado su asiento contable correspondiente.<br><br>**Fallo / Cancelación:** No se registra el movimiento ni se modifican saldos ni asientos. |

### Referencia rápida de campos y asientos por tipo

| Tipo de movimiento | Origen (`cuenta_fondo`) | Destino (`cuenta_fondo`) | Contrapartida contable (`cuenta_contable`) | Asiento generado (Debe / Haber) |
| --- | --- | --- | --- | --- |
| `TRANSFERENCIA_INTERNA` | Obligatorio | Obligatorio (`!= origen`) | Prohibida | **Debe:** Fondo destino / **Haber:** Fondo origen |
| `APORTE_SOCIO` | Prohibido | Obligatorio | Obligatoria (Patrimonio Neto) | **Debe:** Fondo destino / **Haber:** Contrapartida |
| `INGRESO_EXTRA` | Prohibido | Obligatorio | Obligatoria (Ingreso) | **Debe:** Fondo destino / **Haber:** Contrapartida |
| `RETIRO_SOCIO` | Obligatorio | Prohibido | Obligatoria (Patrimonio Neto) | **Debe:** Contrapartida / **Haber:** Fondo origen |
| `GASTO_MENOR` | Obligatorio | Prohibido | Obligatoria (Egreso) | **Debe:** Contrapartida / **Haber:** Fondo origen |

---

## CRUD-CAJ-01: ABM de cajas físicas y cuentas de fondo

- **Actor:** `SUPERADMIN` (único rol con acceso a configuración y tesorería).
- **Precondiciones:** usuario autenticado, activo `[RN-SEG-03]` y con el permiso correspondiente `[RN-SEG-01]`. Toda acción de escritura registra `usuario_id` `[RN-SEG-02]`.
- **Dependencia de alta:** primero debe existir la `cuenta_contable` (tipo `ACTIVO`, `imputable = true`, `activo = true`), luego se crea la `cuenta_fondo`, y por último —si corresponde a un puesto de cobro— se crea la `caja` física apuntando a esa cuenta de fondo.

### 1. Cuentas de fondo

| Operación | Permiso sugerido | Datos principales | Validaciones y reglas aplicables |
| --- | --- | --- | --- |
| **Listar / Ver** | `cuentas_fondo:leer` | Filtros opcionales por `tipo` y `activo`. | Muestra `nombre`, `tipo`, `saldo_actual` y cuenta contable vinculada. |
| **Crear** | `cuentas_fondo:crear` | `nombre`, `tipo` (efectivo, caja fuerte, banco, billetera), `cuenta_contable_id`. | La cuenta contable debe existir, ser de tipo `ACTIVO`, `imputable = true`, `activo = true` y no estar asociada a otra cuenta de fondo `[RN-CON-08]`. Nace con `saldo_actual = 0` y `activo = true`. |
| **Editar** | `cuentas_fondo:editar` | `nombre`. | No se permite modificar `saldo_actual` manualmente `[RN-CON-10]`. Si ya tiene movimientos o asientos, tampoco se cambia `tipo` ni `cuenta_contable_id`. |
| **Desactivar** | `cuentas_fondo:desactivar` | `id`. | Baja lógica (`activo = false`), nunca borrado físico si tiene historial `[RN-SEG-04]`. Rechazar si `saldo_actual != 0` `[RN-COM-07]` o si está asignada a una caja física activa. |
| **Reactivar** | `cuentas_fondo:editar` | `id`. | Pasa a `activo = true` solo si su `cuenta_contable` vinculada sigue activa `[RN-CON-08]`. |

### 2. Cajas físicas

| Operación | Permiso sugerido | Datos principales | Validaciones y reglas aplicables |
| --- | --- | --- | --- |
| **Listar / Ver** | `cajas:leer` | Filtro opcional por `activo`. | Muestra `nombre`, `cuenta_fondo` asociada, `activo` y si tiene una sesión `ABIERTA` en curso. |
| **Crear** | `cajas:crear` | `nombre` (ej. *Caja 1*, *Caja 2*), `cuenta_fondo_id`. | La cuenta de fondo debe existir, estar activa, ser de tipo efectivo y no estar asignada a otra caja `[RN-CAJ-05]`. Nace con `activo = true`. |
| **Editar** | `cajas:editar` | `nombre`. | No se permite reasignar `cuenta_fondo_id` si la caja ya tuvo sesiones registradas, para preservar la trazabilidad del arqueo. |
| **Desactivar** | `cajas:desactivar` | `id`. | Baja lógica (`activo = false`), sin borrado físico `[RN-SEG-04]`. Rechazar si la caja tiene una sesión `ABIERTA` `[RN-COM-07]`. |
| **Reactivar** | `cajas:editar` | `id`. | Pasa a `activo = true` solo si su `cuenta_fondo` asociada sigue activa `[RN-CAJ-05]`. |

> **Nota sobre saldo inicial:** Toda cuenta de fondo nace en `0`. El efectivo o saldo bancario existente al inaugurar el sistema se carga mediante un asiento manual de apertura (`CU-CON-01`) o con `CU-CAJ-03` (`APORTE_SOCIO` / `TRANSFERENCIA_INTERNA`).