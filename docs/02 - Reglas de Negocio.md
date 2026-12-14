- **Proyecto:** Supermarket
- **Versión del documento:** v1.2
- **Estado:** Borrador actualizado
- **Última actualización:** 2026-12-14
- **Convención de IDs:** `RN-<MODULO>-<NN>` (`CAJ`, `VEN`, `PRO`, `FIA`, `STK`, `COM`, `CON`, `SEG`)
- **Capas de validación:** `BD` (check/unique/trigger) · `APP` (servicio backend) · `BD + APP` (ambas)

---

## 1. Cajas y Tesorería (`CAJ`)

| ID          | Regla                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       | Capa       | Si no se cumple                                               |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- | ------------------------------------------------------------- |
| `RN-CAJ-01` | Cada caja física puede tener como máximo 1 sesión `ABIERTA` a la vez (índice único parcial `WHERE estado = 'ABIERTA'`).                                                                                                                                                                                                                                                                                                                                                                                                                     | `BD + APP` | Rechazar apertura con error `409`.                            |
| `RN-CAJ-02` | Toda operación que acredite o debite una cuenta de fondo asociada a una caja (`cajas.cuenta_fondo_id`) —ventas, cobros, devoluciones, pagos a proveedores o movimientos de fondo (origen o destino)— debe referenciar su `sesion_caja_id` `ABIERTA`.                                                                                                                                                                                                                                                                                        | `APP`      | Rechazar operación con `409`; exigir turno abierto.           |
| `RN-CAJ-03` | Al cerrar, el sistema calcula `efectivo_esperado` = `monto_inicial` + efectivo cobrado en ventas y cobros + ingresos por `movimientos_fondo` a la caja - efectivo devuelto - pagos a proveedores en efectivo - egresos por `movimientos_fondo` desde la caja. El cajero solo carga `efectivo_declarado`. Si difieren, el cierre **se permite** y genera un asiento con concepto `DIFERENCIA_CAJA` vinculado a la sesión (faltante: debe `DIFERENCIA_CAJA` / haber fondo de la caja; sobrante: inverso). Si coinciden, no se genera asiento. | `APP`      | Rollback del cierre si falla el asiento de diferencia.        |
| `RN-CAJ-04` | Coherencia de estado: una sesión `ABIERTA` no tiene datos de cierre; una `CERRADA` tiene usuario, fecha, efectivo declarado y esperado. `monto_inicial >= 0` y `efectivo_declarado >= 0`.                                                                                                                                                                                                                                                                                                                                                   | `BD`       | Bloqueado por `CHECK` en `sesiones_caja`.                     |
| `RN-CAJ-05` | Cada caja tiene una cuenta de fondo propia y exclusiva (`cajas.cuenta_fondo_id` único).                                                                                                                                                                                                                                                                                                                                                                                                                                                     | `BD`       | Bloqueado por restricción `UNIQUE`.                           |
| `RN-CAJ-06` | Un movimiento de fondo exige `monto > 0` y su tipo define sus extremos: `TRANSFERENCIA_INTERNA` (origen y destino); `APORTE_SOCIO` e `INGRESO_EXTRA` (solo destino); `RETIRO_SOCIO` y `GASTO_MENOR` (solo origen). Origen y destino no pueden ser la misma cuenta.                                                                                                                                                                                                                                                                          | `BD`       | Bloqueado por `CHECK` en `movimientos_fondo`.                 |
| `RN-CAJ-07` | La cuenta contable de contrapartida es obligatoria solo cuando uno de los extremos es externo (aportes, retiros, gastos, ingresos extra) y prohibida en transferencias internas.                                                                                                                                                                                                                                                                                                                                                            | `BD`       | Bloqueado por `CHECK` en `movimientos_fondo`.                 |
| `RN-CAJ-08` | Al abrir una sesión, `monto_inicial` se precarga con `cuentas_fondo.saldo_actual` de la caja. Si difiere del efectivo físico contado, primero (o en la misma apertura) debe registrarse un ajuste/diferencia para no descalzar el saldo contable del arqueo.                                                                                                                                                                                                                                                                                | `APP`      | Rechazar apertura con `422` si no se justifica la diferencia. |
| `RN-CAJ-09` | Las cuentas de fondo de tipo efectivo (cajas y caja fuerte) no pueden quedar con `saldo_actual < 0` tras un egreso (`compra_pagos`, `devoluciones`, `RETIRO_SOCIO`, `GASTO_MENOR`, `TRANSFERENCIA_INTERNA`).                                                                                                                                                                                                                                                                                                                                | `APP`      | Rechazar operación con `409` indicando saldo insuficiente.    |

## 2. Ventas, Pagos y Devoluciones (`VEN`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-VEN-01` | Los pagos deben cubrir el total exacto del ticket: `SUM(venta_pagos.monto_base) = ventas.subtotal` y `SUM(venta_pagos.monto) = ventas.total`, con `monto_base > 0` y `monto > 0` en cada pago. | `APP` | Rechazar confirmación de venta con `422`. |
| `RN-VEN-02` | Si una venta usa un medio con `usa_fondo_caja = true`, el dinero impacta en `cajas.cuenta_fondo_id` de la sesión activa. | `APP` | Resolver dinámicamente antes de guardar. |
| `RN-VEN-03` | **Anulación:** solo se anula una venta `CONFIRMADA`, con motivo, usuario y fecha, y requiere el permiso `ventas:anular` (no lo tiene `VENDEDOR`). Genera en la misma transacción: contra-asiento, movimientos `ANULACION_VENTA` por cada ítem que controla stock y reversa del saldo del cliente si hubo cuenta corriente. Una venta anulada no se puede volver a anular ni devolver. Una venta con devoluciones registradas no se puede anular. | `BD + APP` | Rechazar con `409`; el `CHECK` de `ventas` impide `ANULADA` sin motivo/usuario/fecha. |
| `RN-VEN-04` | **Devolución:** requiere permiso `devoluciones:crear`, `motivo`, sesión de caja `ABIERTA` (si el reintegro usa fondo de caja) y venta `CONFIRMADA`. Por cada `venta_item`, la suma devuelta (`devolucion_items.cantidad`) no supera lo vendido. El monto se calcula sobre `venta_items.subtotal / cantidad` (ya neto de promociones por ítem/combo, sin prorratear recargos/descuentos de medio de pago). | `APP` | Rechazar con `422` indicando el máximo devolvible. |
| `RN-VEN-05` | **Reintegro de la devolución:** se realiza por el `medio_pago_id` elegido. Si usa fondo de caja, egresa de la sesión activa (`RN-CAJ-02`). Si es cuenta corriente, exige `cliente_id` en la venta y descuenta su saldo (puede dejar saldo a favor). Si `reingresa_stock = false` (o no controla stock / es ítem libre), no se revierte el CMV: el costo queda como pérdida. | `APP` | Rechazar con error `422`. |
| `RN-VEN-06` | Matemática del ticket: por ítem, `subtotal = round(cantidad * precio_unitario, 2) - descuento_monto` (toda promoción, incluidos combos, se prorratea en `descuento_monto`) y `cantidad_unidades = cantidad * unidades_por_bulto`. En cabecera: `ventas.subtotal = SUM(venta_items.subtotal)`, `descuento_total = SUM(venta_pagos.descuento)`, `recargo_total = SUM(venta_pagos.recargo)` y `total = subtotal - descuento_total + recargo_total`, con `total >= 0`. | `BD + APP` | `CHECK` por fila en `ventas` y `venta_items`; sumatorias validadas en `APP`. |
| `RN-VEN-07` | Un ítem libre (`producto_id` nulo) exige `descripcion` y `rubro_id`, no mueve stock y no participa de promociones por producto. | `BD + APP` | Rechazar con `CHECK` en `venta_items`. |
| `RN-VEN-08` | Cada ítem guarda un snapshot de `rubro_id` (por defecto el del producto, editable en mostrador, ej: verdulería) y `costo_unitario` (`productos.precio_compra` vigente al vender; `0` para ítems libres). Se usa para el CMV y no cambia después. | `APP` | Resolver antes de guardar. |
| `RN-VEN-09` | Si el código escaneado tiene `precio_especial` (no nulo y `> 0`), ese valor es el precio de la presentación y reemplaza al cálculo estándar (`precio_venta * unidades_por_bulto`). | `BD + APP` | `CHECK (precio_especial > 0)`; si es nulo, aplicar `precio_venta * unidades_por_bulto`. |
| `RN-VEN-10` | Los productos `UNIDAD` solo admiten cantidades enteras; `KG` y `LITRO` admiten hasta 3 decimales. | `APP` | Rechazar ítem con error `422`. |
| `RN-VEN-11` | Toda venta se asocia a una sesión de caja `ABIERTA` y confirmar una venta es atómico: ventas, ítems, pagos, movimientos de stock, saldo del cliente y asientos se guardan juntos o no se guarda nada. | `APP` | Rollback de la transacción completa. |
| `RN-VEN-12` | Si se anula una venta que usó fondo de caja (`usa_fondo_caja = true`) cuya sesión original ya está `CERRADA`, el egreso de reversa no modifica la sesión cerrada: debe imputarse a la sesión `ABIERTA` actual de esa caja o a una cuenta de fondo alternativa elegida por quien anula. | `APP` | Rechazar con `409` si no se indica fondo de egreso válido. |

## 3. Promociones y Recargos (`PRO`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-PRO-01` | Solo se aplican promociones con `activo = true` y fecha/hora actual (en `configuracion_local.zona_horaria`) dentro de `[fecha_inicio, fecha_fin]` inclusive. | `APP` | Ignorar promoción al calcular carrito. |
| `RN-PRO-02` | Un medio de pago no puede tener recargo y descuento porcentual al mismo tiempo. | `BD` | Bloqueado por `CHECK` en `medios_pago`. |
| `RN-PRO-03` | Si dos promociones compiten sobre el mismo producto, **no se acumulan**: gana la que le da mayor ahorro al cliente (cada línea guarda una sola `promocion_id`). | `APP` | Aplicar la de mayor ahorro. |
| `RN-PRO-04` | Los campos de cada promoción deben ser coherentes con su `tipo`: `LLEVA_PAGA` exige `cantidad_paga < cantidad_requerida`; `PORCENTAJE` exige `0 < porcentaje <= 100`; `PRECIO_CANTIDAD` exige `cantidad_requerida > 1` y `precio_promocional > 0`; `COMBO` exige `precio_promocional > 0` y al menos 2 ítems/productos en `promocion_productos`. | `BD + APP` | `CHECK` de columnas en `promociones`; presencia de filas en `promocion_productos` validada en `APP`. |
| `RN-PRO-05` | Una promoción aplica a productos específicos, a una categoría o a un rubro, nunca a categoría y rubro a la vez. Los `COMBO` solo aplican a sus productos. | `BD` | Bloqueado por `CHECK` en `promociones`. |
| `RN-PRO-06` | El recargo o descuento de un medio de pago se calcula sobre el `monto_base` de ese pago (después de promociones). En `venta_pagos` el recargo y el descuento son excluyentes y `monto = monto_base + recargo - descuento`. | `BD + APP` | Bloqueado por `CHECK` en `venta_pagos`. |
| `RN-PRO-07` | El recargo/descuento del medio de pago es un valor **sugerido**: el mostrador lo aplica por defecto, pero un usuario con permiso puede quitarlo en esa venta. | `APP` | Rechazar modificación sin permiso. |

## 4. Clientes y Cuenta Corriente (`FIA`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-FIA-01` | Si un pago usa un medio con `es_cuenta_corriente = true`, la venta exige `cliente_id` activo. | `APP` | Rechazar venta sin cliente asignado. |
| `RN-FIA-02` | Al pagar con cuenta corriente debe cumplirse `saldo + monto <= limite_credito`. | `APP` | Rechazar ese pago; el cajero puede cobrar con otro medio o un `SUPERADMIN` puede subir el límite. |
| `RN-FIA-03` | Los cobros de cuenta corriente (`cobros_cliente`) tienen `monto > 0`. Si el cliente paga de más se **permite**: el saldo queda negativo (saldo a favor) y se muestra una advertencia antes de confirmar. | `BD + APP` | Rechazar monto `<= 0`. |
| `RN-FIA-04` | Un cobro en efectivo de una caja exige sesión `ABIERTA` y se acredita en el fondo de esa caja; un cobro por transferencia o similar se acredita en la cuenta de fondo elegida, sin sesión. | `APP` | Rechazar operación; exigir turno abierto. |
| `RN-FIA-05` | `clientes.limite_credito` se inicializa desde `configuracion_local.limite_credito_default` y nunca es negativo. El DNI es obligatorio y único. | `BD + APP` | Bloqueado por `CHECK` y `UNIQUE`. |
| `RN-FIA-06` | `clientes.saldo` es un caché: se actualiza en la misma transacción que la venta, el cobro, la devolución o la anulación. Un cliente con saldo distinto de cero no se puede desactivar. | `APP` | Rechazar con error `409`. |
| `RN-FIA-07` | `cobros_cliente`, `compra_pagos` y `movimientos_fondo` son inmutables en v1 (no se editan ni anulan); un error de carga se corrige con un movimiento/asiento compensatorio auditable. | `BD + APP` | Bloquear modificación/borrado. |

## 5. Stock y Catálogo (`STK`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-STK-01` | Si `configuracion_local.permite_stock_negativo = false` y `controla_stock = true`, no se puede vender más que `stock_actual`. | `APP` | Rechazar venta indicando faltante. |
| `RN-STK-02` | Si un producto devuelto vuelve dañado (`reingresa_stock = false`), no se crea movimiento en `movimientos_stock`. | `APP` | Solo impactar contabilidad. |
| `RN-STK-03` | Todo cambio de `precio_compra` o `precio_venta` crea un registro en `historial_precios` (valores anterior y nuevo, usuario y fecha) en la misma transacción. Si no hay cambio, no se registra. Se exige `precio_compra >= 0` y `precio_venta >= 0`. Al confirmar una compra, `precio_compra` se actualiza con el `costo_unitario` del ítem; anular la compra **no** revierte automáticamente `precio_compra` (se corrige manualmente si hubo error). | `BD + APP` | `CHECK` de no negatividad; rollback si falla el historial. |
| `RN-STK-04` | `movimientos_stock` es inmutable: no se edita ni se borra; las correcciones son nuevos movimientos. `stock_actual` es un caché que se actualiza en la misma transacción que el movimiento. | `BD + APP` | Bloqueado por trigger de inmutabilidad. |
| `RN-STK-05` | La `cantidad` de un movimiento es siempre positiva y la dirección depende del tipo: `VENTA`, `MERMA` y `ANULACION_COMPRA` son salidas; `COMPRA`, `ANULACION_VENTA` y `DEVOLUCION_CLIENTE` son entradas; `AJUSTE` puede ser cualquiera. | `BD` | Bloqueado por `CHECK` en `movimientos_stock`. |
| `RN-STK-06` | `MERMA` y `AJUSTE` exigen `motivo`. | `BD` | Bloqueado por `CHECK` en `movimientos_stock`. |
| `RN-STK-07` | Cada documento de origen (ítem de venta, de compra o de devolución) genera como máximo 1 movimiento de cada tipo, y su referencia debe ser coherente con el tipo. | `BD` | Bloqueado por índices únicos y `CHECK`. |
| `RN-STK-08` | Los productos con `controla_stock = false` y los ítems libres no generan movimientos de stock. | `APP` | No crear movimiento. |
| `RN-STK-09` | El `plu` y cada `codigo` de barras son únicos en todo el catálogo; `unidades_por_bulto > 0`. | `BD` | Bloqueado por `UNIQUE` y `CHECK`. |
| `RN-STK-10` | Si `stock_actual <= stock_minimo`, el producto aparece en el reporte de reposición. No bloquea la venta. | `APP` | Solo alerta. |

## 6. Proveedores y Compras (`COM`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-COM-01` | No se puede cargar dos veces el mismo `nro_comprobante` para el mismo proveedor mientras la compra esté `CONFIRMADA` (índice único parcial `WHERE estado = 'CONFIRMADA'`, permitiendo recargar una factura anulada). | `BD + APP` | Rechazar con `409`. |
| `RN-COM-02` | `estado_pago` se calcula solo, nunca lo elige el usuario: `PENDIENTE` si no hay pagos, `PARCIAL` si los pagos suman menos que `total`, `PAGADO` si lo igualan. No se puede pagar de más: la suma de `compra_pagos.monto` no puede superar `compras.total` ni se puede pagar una compra `ANULADA`. | `APP` | Rechazar pago indicando el saldo pendiente. |
| `RN-COM-03` | Por ítem, `cantidad_unidades = cantidad_bultos * unidades_por_bulto` y `subtotal = round(cantidad_unidades * costo_unitario, 2)`. En cabecera, `total = SUM(subtotal)`. Confirmar una compra genera movimientos `COMPRA`, suma su total al `saldo` del proveedor y crea el asiento, todo en una transacción. | `BD + APP` | `CHECK` por ítem en `BD`; sumatoria y atomicidad en `APP`. |
| `RN-COM-04` | **Anulación de compras:** solo se puede anular una compra en `estado_pago = PENDIENTE` (los pagos no se revierten). Exige motivo, usuario y fecha, genera movimientos `ANULACION_COMPRA`, contra-asiento y resta el total del saldo del proveedor. Si el stock no alcanza y no se permite stock negativo, se rechaza (`RN-STK-01`). | `BD + APP` | Rechazar con `409`. |
| `RN-COM-05` | Un pago en efectivo sale del fondo de la caja de la sesión `ABIERTA` (`RN-CAJ-02`); un pago desde caja fuerte, banco o billetera sale de esa cuenta de fondo, sin sesión. `monto > 0`. | `APP` | Rechazar operación. |
| `RN-COM-06` | No se cargan compras a proveedores inactivos. | `APP` | Rechazar con error `422`. |
| `RN-COM-07` | No se puede desactivar un proveedor con `saldo != 0`, una cuenta de fondo con `saldo_actual != 0` ni una caja que tenga una sesión `ABIERTA`. | `APP` | Rechazar con `409`. |

## 7. Contabilidad (`CON`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-CON-01` | Todo asiento contable debe tener al menos 2 líneas y cumplir `SUM(debe) = SUM(haber)`. | `BD + APP` | Validado en `APP` y reforzado con `CONSTRAINT TRIGGER ... DEFERRABLE INITIALLY DEFERRED`. |
| `RN-CON-02` | Los asientos y sus líneas nunca se editan ni borran; las anulaciones generan un contra-asiento con `reversa_asiento_id`. | `BD` | Bloqueado por trigger de inmutabilidad. |
| `RN-CON-03` | Solo las cuentas con `imputable = true` y `activo = true` reciben líneas de asiento. Toda cuenta con `padre_id` debe apuntar a una cuenta con `imputable = false` y del mismo `tipo`. Una cuenta con líneas de asiento registradas no puede pasar a `imputable = false`. | `BD + APP` | Rechazar con `422`/`409`; trigger de validación en `BD`. |
| `RN-CON-04` | Cada línea tiene `debe > 0` o `haber > 0`, nunca ambos ni ninguno. | `BD` | Bloqueado por `CHECK` en `lineas_asiento`. |
| `RN-CON-05` | Un asiento se vincula como máximo a 1 documento de origen (venta, cobro, compra, pago, movimiento de fondo o stock, devolución o sesión). Los asientos manuales (ej: apertura) no tienen origen. | `BD` | Bloqueado por `CHECK` en `asientos_contables`. |
| `RN-CON-06` | Un asiento solo puede ser revertido una vez, y el contra-asiento invierte `debe` y `haber` del original. | `BD + APP` | Bloqueado por `UNIQUE` en `reversa_asiento_id`. |
| `RN-CON-07` | Las cuentas se resuelven por `cuentas_automaticas`, cuyos conceptos obligatorios (`VENTAS`, `MERCADERIAS`, `DEUDORES`, `PROVEEDORES`, `AJUSTES_STOCK`, `CMV`, `DIFERENCIA_CAJA`, `DESCUENTOS_OTORGADOS`, `RECARGOS_FINANCIEROS`) deben apuntar a cuentas `imputable = true` y `activo = true`. No se puede desactivar una cuenta mientras esté asignada en `cuentas_automaticas`. | `APP` | Error `500` con alerta a `SUPERADMIN` si falta configuración al operar; `409` al intentar desactivar. |
| `RN-CON-08` | Cada cuenta de fondo tiene una cuenta contable exclusiva (1 a 1) de tipo `ACTIVO`, `imputable = true` y `activo = true`. | `BD + APP` | `UNIQUE` en `BD`; tipo y estado validados en `APP`. |
| `RN-CON-09` | Al vender se registra el CMV (`CMV` contra `MERCADERIAS`) por la suma de `costo_unitario * cantidad_unidades` de los ítems, **solo cuando el monto total del CMV sea `> 0`** (evitando líneas en cero que violen `RN-CON-04`). | `APP` | Omitir líneas si CMV = 0; rollback si falla cuando CMV > 0. |
| `RN-CON-10` | **Reconciliación de cachés:** `cuentas_fondo.saldo_actual`, `productos.stock_actual`, `clientes.saldo` y `proveedores.saldo` deben coincidir con lo que se deriva de sus movimientos y asientos. Se verifica con un proceso programado diario. | `APP` | Alertar a `SUPERADMIN`; no se autocorrige. |

## 8. Seguridad, Sesiones e Idempotencia (`SEG`)

| ID | Regla | Capa | Si no se cumple |
| --- | --- | --- | --- |
| `RN-SEG-01` | Toda acción se autoriza contra los permisos (`recurso:accion`) del rol del usuario. | `APP` | Responder `403`. |
| `RN-SEG-02` | Toda operación registra el `usuario_id` que la realizó; las anulaciones registran además motivo y fecha. | `BD + APP` | Rechazar operación sin usuario. |
| `RN-SEG-03` | Un usuario inactivo no puede iniciar sesión ni operar; al desactivarlo se revocan todas sus sesiones activas en `sesiones_usuario`. | `APP` | Responder `401`. |
| `RN-SEG-04` | Productos, clientes, proveedores, medios de pago, cajas y usuarios con historial no se eliminan: se desactivan. | `BD + APP` | Bloqueado por claves foráneas. |
| `RN-SEG-05` | El email de usuario es único sin distinguir mayúsculas. | `BD` | Bloqueado por `UNIQUE` sobre `lower(email)` o `citext`. |
| `RN-SEG-06` | **Sesiones web:** los refresh tokens se almacenan hasheados en `sesiones_usuario` y rotan en cada renovación. Si se intenta reutilizar un token ya revocado, se revocan todas las sesiones activas de ese usuario. | `BD + APP` | Responder `401` y exigir nuevo login. |
| `RN-SEG-07` | **Idempotencia:** la creación de `ventas`, `compras`, `cobros_cliente`, `compra_pagos`, `movimientos_fondo` y `devoluciones` exige un `idempotency_key` (UUID) generado por el cliente. Si llega un reintento con una clave ya registrada, se devuelve la operación existente sin duplicar stock, saldos ni asientos. | `BD + APP` | Controlado por `UNIQUE` en `idempotency_key`; devolver recurso existente. |

---

## 9. Matriz de estados permitidos

| Entidad               | Estado inicial | Transiciones válidas                                                            | Notas                                                                                          |
| --------------------- | -------------- | ------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `sesiones_caja`       | `ABIERTA`      | `ABIERTA` -> `CERRADA`                                                          | Una vez cerrada no se reabre.                                                                  |
| `ventas`              | `CONFIRMADA`   | `CONFIRMADA` -> `ANULADA`                                                       | Exige motivo, usuario y contra-asiento. No se anula si tiene devoluciones. `ANULADA` es final. |
| `compras`             | `CONFIRMADA`   | `CONFIRMADA` -> `ANULADA`                                                       | Solo si `estado_pago = PENDIENTE`. Exige motivo, usuario y contra-asiento. `ANULADA` es final. |
| `compras.estado_pago` | `PENDIENTE`    | `PENDIENTE` -> `PARCIAL` -> `PAGADO` (o `PENDIENTE` -> `PAGADO` con pago total) | Calculado automáticamente; nunca retrocede ni se edita a mano.                                 |
| `devoluciones`        | (sin estado)   | —                                                                               | Inmutables: un error se corrige con un ajuste, no se anula.                                    |
| `cobros_cliente`      | (sin estado)   | —                                                                               | Inmutables en v1 (`RN-FIA-07`): un error se corrige con movimiento/asiento compensatorio.      |
| `compra_pagos`        | (sin estado)   | —                                                                               | Inmutables en v1 (`RN-FIA-07`): un error se corrige con movimiento/asiento compensatorio.      |
| `movimientos_fondo`   | (sin estado)   | —                                                                               | Inmutables en v1 (`RN-FIA-07`): un error se corrige con movimiento/asiento compensatorio.      |