- **Proyecto:** Supermarket
- **Versión del documento:** v1.1
- **Estado:** Borrador
- **Última actualización:** 2026-12-07

## 1. Problema y objetivo

Reemplazar el registro manual en cuadernos de ventas, fiados y pagos a mayoristas por un sistema centralizado de mostrador, stock y tesorería, con contabilidad automática por detrás, sin frenar nunca la atención al cliente en caja.

## 2. Realidad operativa del local

| Aspecto | Cómo funciona hoy / Condición real | Impacto en el sistema |
| --- | --- | --- |
| Cajas | 1 caja principal, con posibilidad de sumar una 2da. | Cada caja física tiene su propio fondo (`cajas.cuenta_fondo_id`) y su propia sesión (turno). |
| Balanza | Sin impresora de código de barras. | Carga manual por PLU (`productos.plu`), peso o monto directo. |
| Lector de códigos | Lector USB que escribe como teclado (EAN-13). | Los códigos se guardan como texto en `producto_codigos.codigo` para preservar ceros; un producto puede tener varios códigos (unidad, pack). |
| Rubros de terceros | Se cobra verdulería en la misma caja. | Separar ventas por `rubro_id` (a nivel ítem) para liquidación. |
| Fiado | Los clientes de confianza llevan mercadería y pagan después, en una o varias veces. | Cuenta corriente por cliente con `limite_credito` y `saldo`; los pagos se registran en `cobros_cliente`. |
| Proveedores | Se compra a mayoristas por bulto, con pago contado, parcial o diferido. | Compras por bulto (`compra_items`), saldo por proveedor y pagos parciales (`compra_pagos`). |
| Conectividad | Internet puede cortarse y el local tiene losa (sin señal 4G adentro); las cajas no pueden frenarse nunca. | Servidor único en PC física del local (LAN con IP fija y UPS) para operar 100% sin internet. Acceso remoto en tiempo real para administración vía Cloudflare Tunnel (sin abrir puertos) y backups automáticos en Google Drive. |

## 3. Actores y roles

| Rol (`roles.nombre`) | Responsabilidad principal | Restricciones clave |
| --- | --- | --- |
| `VENDEDOR` | Abrir/cerrar turno, cobrar ventas, registrar cobros de fiado. | No anula ventas cerradas ni edita costos. |
| `SUPERVISOR` | Cargar compras, mermas, ajustes y actualizar precios. | No accede a retiros de caja fuerte ni balances. |
| `SUPERADMIN` | Configuración general, tesorería, plan de cuentas y reportes. | Acceso total con auditoría por usuario. |

Los permisos finos se definen por rol en `rol_permisos`, con formato `recurso:accion` (ej: `ventas:crear`, `ventas:anular`). Un usuario puede tener más de un rol (`usuario_roles`).

## 4. Alcance de la v1

### Incluido
- [ ] **Mostrador (POS):** ventas por código de barras, packs, PLU, ítems libres, pagos combinados, fiados, devoluciones parciales o totales, anulación de ventas.
- [ ] **Promociones y pagos:** 2x1, 3x2, combos, precio por cantidad, descuento porcentual (por producto, categoría o rubro), recargos/descuentos por medio de pago.
- [ ] **Clientes y fiados:** alta de clientes por DNI, límite de crédito inicial tomado de la configuración del local, saldo de cuenta corriente, registro de cobros (efectivo, transferencia, etc.) y saldo a favor.
- [ ] **Compras y proveedores:** alta de proveedores, carga de compras por bulto con comprobante, pagos parciales o totales desde cualquier cuenta de fondo, estado de pago automático, saldo de deuda por proveedor, anulación de compras.
- [ ] **Stock y precios:** stock por movimientos (compra, venta, merma, ajuste, devolución, anulaciones), stock mínimo con alerta, historial de cambios de precio de compra y venta, categorías y rubros.
- [ ] **Caja, tesorería y contabilidad:** apertura y cierre de caja con arqueo, cuentas de fondo (cajas, caja fuerte, bancos, billeteras), movimientos entre fondos (transferencias, aportes y retiros de socios, gastos menores, ingresos extra), plan de cuentas, asientos automáticos por operación, contra-asientos por anulación.
- [ ] **Usuarios y seguridad:** usuarios, roles y permisos, sesiones revocables (`sesiones_usuario`) y auditoría por usuario en toda operación.

### Fuera de alcance (explícito para v1)
- **Facturación electrónica (ARCA/AFIP) e IVA:** no se emiten comprobantes fiscales ni CAE.
- **Multi-sucursal / Multi-depósito:** el sistema opera sobre un único local (`configuracion_local.id = 1`).
- **Modo offline-first / sincronización multi-base:** existe una única base de datos en el servidor local; no hay réplicas escribibles en la nube.
- **Costeo FIFO / CPP:** el CMV se calcula con el último `precio_compra` vigente al vender.
- **Devoluciones a proveedor y notas de crédito de compras:** una compra solo se puede anular completa (y solo si no tiene pagos).
- **Lotes y vencimientos:** el stock se maneja por producto, sin trazabilidad por lote.
- **Multi-moneda:** todo se registra en pesos argentinos.
- **Cheques diferidos y conciliación bancaria automática:** los medios con banco impactan en la cuenta de fondo al momento del cobro/pago.
- **Sueldos, liquidación de empleados y rendición a dueños de rubros de terceros:** el sistema solo provee el reporte de ventas por `rubro_id`; la liquidación se hace por fuera.
- **Tienda online / ventas remotas.**

## 5. Supuestos y restricciones técnicas
- **Stack:** Backend en Java (Spring Boot), Frontend web en React servido vía Nginx (rutas relativas `/api/*`), base de datos PostgreSQL.
- **Base de datos:** PostgreSQL con precisión `numeric` para dinero y cantidades (dinero en 2 decimales; cantidades en 3; costo unitario en 4).
- **Idempotencia:** las operaciones transaccionales críticas (`ventas`, `compras`, `cobros_cliente`, `compra_pagos`, `movimientos_fondo`, `devoluciones`) exigen `idempotency_key` (UUID generado en React) para evitar duplicados por doble clic o micro-cortes de red.
- **Trazabilidad:** los movimientos de stock y asientos contables son inmutables (solo se corrigen por ajuste o contra-asiento).
- **Cachés reconciliables:** `productos.stock_actual`, `clientes.saldo`, `proveedores.saldo` y `cuentas_fondo.saldo_actual` son cachés derivados de movimientos y asientos; se actualizan en la misma transacción que la operación y se pueden reconciliar contra su fuente.
- **Contabilidad automática:** las cuentas contables que usa cada operación se resuelven por `cuentas_automaticas` (concepto → cuenta), sin cuentas hardcodeadas en el código.
- **Fechas y zona horaria:** `timestamptz` almacenadas en UTC; el corte diario para reportes se calcula usando `configuracion_local.zona_horaria` (default `America/Argentina/Buenos_Aires`).
- **Identificadores:** `bigint` autoincremental; códigos de barras como texto.
- **Bajas lógicas:** las entidades maestras se desactivan (`activo = false`), no se borran.
- **Seguridad:** autenticación por email y contraseña (`password_hash`), JWT de acceso de vida corta y refresh tokens con rotación y revocación en `sesiones_usuario`; autorización por roles y permisos.
- **Hardware:** lector de códigos de barras USB (modo teclado); sin impresora fiscal ni de etiquetas de balanza. Ticket no fiscal opcional.
- **Despliegue:** Docker Compose en PC servidor local (LAN con IP fija y UPS), sin dependencias de hardware propietario. Acceso web externo en tiempo real mediante Cloudflare Tunnel.
- **Backups:** `pg_dump` comprimido ejecutado automáticamente cada 2 a 4 horas y subido a Google Drive vía `rclone` (solo para recuperación ante fallas de hardware).

## 6. Glosario del negocio

| Término                      | Definición exacta en este sistema                                                                               |
| ---------------------------- | --------------------------------------------------------------------------------------------------------------- |
| **Categoría**                | Agrupación del producto para catálogo (ej: Lácteos, Gaseosas).                                                  |
| **Rubro**                    | Sector comercial para reportes de venta y liquidación (ej: Almacén, Verdulería).                                |
| **Cuenta de fondo**          | Lugar real donde vive el dinero (Caja 1, Caja Fuerte, Banco Galicia).                                           |
| **Medio de pago**            | Botón operativo del mostrador (Efectivo, Débito Galicia, Cuenta Corriente).                                     |
| **Bulto**                    | Presentación cerrada que agrupa varias unidades base (ej: pack de 6).                                           |
| **Sesión de caja**           | Turno de una caja física, desde que se abre con un monto inicial hasta que se cierra con arqueo.                |
| **PLU**                      | Código numérico corto de un producto pesable, que se carga a mano en el mostrador.                              |
| **Fiado / Cuenta corriente** | Venta cuyo pago queda como deuda del cliente (`clientes.saldo` positivo) hasta que registra un cobro.           |
| **Saldo a favor**            | Saldo negativo de un cliente: el local le debe mercadería o dinero.                                             |
| **Merma**                    | Baja de stock por rotura, vencimiento o pérdida; exige motivo.                                                  |
| **Ajuste de stock**          | Corrección manual de stock (entrada o salida) tras un conteo; exige motivo.                                     |
| **CMV**                      | Costo de mercadería vendida: `costo_unitario × cantidad_unidades` de cada ítem, con el costo vigente al vender. |
| **Asiento / Contra-asiento** | Registro contable de una operación / registro que lo revierte cuando la operación se anula.                     |
| **Cuenta imputable**         | Cuenta contable que puede recibir líneas de asiento (las agrupadoras no).                                       |