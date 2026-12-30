# Arquitectura del Frontend: Organización Modular (*Feature-Based*)

- **Proyecto:** Ágora POS (`agora-frontend`)
- **Documento:** `02-arquitectura-modular.md`
- **Stack:** React 19 · TypeScript · Vite · Tailwind CSS v4 · TanStack Query · Axios
- **Versión del documento:** v1.1
- **Última actualización:** 2026-12-28

---

## 1. Decisión Arquitectónica

El frontend de **Ágora POS** adopta una **Arquitectura Modular (*Feature-Based*)** en el código fuente —espejando los dominios del backend—, combinada con una **navegación orientada a flujos de trabajo** que separa la aplicación en dos experiencias visuales:

1. **Modo Mostrador (`/pos`):** interfaz a pantalla completa, operada con lector de código de barras y atajos de teclado, pensada para velocidad de cobro.
2. **Modo Backoffice (`/admin/...`):** interfaz administrativa con menú lateral filtrado dinámicamente por los permisos `recurso:accion` y roles devueltos por `GET /api/auth/me` (`RN-SEG-01`).

---

## 2. ¿Por qué descartar la estructura horizontal tradicional?

Organizar una aplicación POS/ERP con más de 100 endpoints por tipo técnico de archivo (`components/`, `pages/`, `hooks/`, `services/`, `types/`) genera los mismos problemas que el MVC horizontal en el backend:

1. **Dispersión funcional:** mantener la pantalla de ventas implica saltar entre cinco carpetas distintas para tocar tipos, esquemas Zod, llamadas Axios, hooks de React Query y componentes de UI.
2. **Acoplamiento invisible:** cualquier vista termina importando helpers internos de otro módulo sin fronteras claras.
3. **Dificultad de escalado:** al sumar reportes, auditoría o importación Excel, las carpetas globales superan decenas de archivos sin cohesión.

---

## 3. Estructura Elegida: Organización por Módulos

```text
src/
├── app/                         # Composición global de la aplicación
│   ├── providers/               # QueryProvider, AuthProvider, Theme/ToastProvider
│   ├── router/                  # Definición de rutas, RequireAuth, RequirePermission
│   └── layouts/                 # PosLayout (pantalla completa) y AdminLayout (sidebar RBAC)
│
├── shared/                      # Infraestructura transversal (sin imports desde features/)
│   ├── api/                     # Instancia Axios, interceptor JWT + mutex refresh, parser ApiErrorResponse
│   ├── components/              # Componentes shadcn/ui base, DataTable, MoneyInput, ConfirmDialog, Can
│   ├── hooks/                   # usePermission, useIdempotencyKey, useBarcodeScanner
│   ├── types/                   # ApiErrorResponse, EstadoOperacion, FormaPago, PageResponse
│   └── utils/                   # Formateo ARS ($), fechas en zonaHoraria local, ticket @media print
│
└── features/                    # Módulos de dominio espejados con el backend
    ├── auth/                    # Login, perfil (/me), ABM usuarios, ABM roles y permisos
    ├── configuracion/           # Parámetros globales del local (singleton id = 1)
    ├── auditoria/               # Visor paginado y diff visual de auditoria_eventos (V9)
    ├── cajas/                   # Cajas físicas, sesiones (apertura/cierre ciego), mov. de fondo, medios de pago
    ├── catalogo/                # Categorías, rubros, productos, códigos/bultos, Excel (.xlsx) y promociones
    ├── stock/                   # Kardex de producto, registro de mermas y ajustes
    ├── clientes/                # Padrón de clientes, límites de crédito y cobros de cuenta corriente
    ├── proveedores/             # Padrón de proveedores y saldos
    ├── compras/                 # Registro de compras por bulto, pagos y anulaciones
    ├── ventas/                  # Mostrador POS (/simular + confirmar), historial, anulaciones, devoluciones y liquidación
    └── contabilidad/            # Plan de cuentas, cuentas automáticas, fondos, asientos manuales, libros y reconciliación
```

### Anatomía interna de un feature (Ejemplo: `features/ventas/`)

```text
features/ventas/
├── api/
│   ├── ventasApi.ts             # Llamadas Axios: simular, registrar, anular, listar, obtener
│   ├── devolucionesApi.ts       # Llamadas Axios: registrar, listarPorVenta, obtener
│   └── reportesVentasApi.ts     # Llamada Axios: liquidacionPorRubro
├── types/
│   └── ventas.types.ts          # Interfaces alineadas a VentaResponse, SimularVentaResponse, etc.
├── schemas/
│   └── ventas.schemas.ts        # Esquemas Zod para carrito, anulación y devolución
├── hooks/
│   ├── useSimularVenta.ts       # Mutación/query a POST /api/ventas/simular
│   ├── usePosCarrito.ts         # Estado local del carrito, escaneo y cálculo de vuelto
│   └── useVentasQueries.ts      # Hooks TanStack Query + invalidación de cachés relacionados
├── components/
│   ├── CarritoPosTable.tsx      # Grilla de ítems escaneados y promos aplicadas
│   ├── PanelCobroModal.tsx      # Pagos múltiples, omitirAjuste (RBAC) y vuelto efectivo
│   ├── TicketImprimible.tsx     # Comprobante térmico 58mm/80mm (@media print)
│   └── DevolucionModal.tsx      # Selección de ítems, cantidad y flag reingresaStock
└── pages/
    ├── PosPage.tsx              # Pantalla principal del mostrador (/pos)
    ├── VentasHistorialPage.tsx  # Listado por sesión o rango, detalle, reimpresión y anulación
    └── LiquidacionRubrosPage.tsx
```

---

## 4. Mapeo de Backend a Features, Rutas y Permisos

| Feature (`src/features/`) | Endpoints consumidos                                                                   | Rutas principales                                                                                                                                                    | Permiso clave (`RN-SEG-01`)                                                                                                                                              | Notas de contrato                                                                                                                            |
| :------------------------ | :------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------- |
| **`auth`**                | `/api/auth/*`, `/api/usuarios/*`, `/api/roles/*`                                       | `/login`, `/admin/usuarios`, `/admin/roles`                                                                                                                          | Público (login) · `usuarios:gestionar`                                                                                                                                   | `/api/auth/me` devuelve `roles` sin prefijo `ROLE_` (ej. `"SUPERADMIN"`)                                                                     |
| **`configuracion`**       | `/api/configuracion`                                                                   | `/admin/configuracion`                                                                                                                                               | Lectura autenticada · edición `configuracion:gestionar`                                                                                                                  | `PUT` exige `zonaHoraria`; `cuit` y `telefono` son `String`                                                                                  |
| **`auditoria`**           | `/api/auditoria`                                                                       | `/admin/auditoria`                                                                                                                                                   | `auditoria:ver`                                                                                                                                                          | Devuelve `Page<AuditoriaEventoResponse>` (espejar en `PageResponse`)                                                                         |
| **`cajas`**               | `/api/cajas/*`, `/api/sesiones-caja/*`, `/api/movimientos-fondo`, `/api/medios-pago/*` | `/pos/turno`, `/admin/cajas`, `/admin/sesiones`, `/admin/medios-pago`, `/admin/movimientos-fondo`                                                                    | `cajas:operar` · `cajas:gestionar` · `cajas:auditar` · lectura `medios-pago` también `ventas:crear` · `movimientos-fondo` también `contabilidad:gestionar`               | `movimientos-fondo` expone `GET` por rango/tipo/fondo (omite contrapartida sin `contabilidad:gestionar`) y `POST`; `cajas` omite `saldoActual` si tiene turno abierto sin auditoría/gestión |
| **`catalogo`**            | `/api/productos/*`, `/api/categorias/*`, `/api/rubros/*`, `/api/promociones/*`         | `/admin/productos`, `/admin/productos/excel`, `/admin/categorias-rubros`, `/admin/promociones`                                                                       | `productos:ver` · `productos:gestionar`                                                                                                                                  | `productos` incluye `imagenUrl` (V10) y omite `precioCompra*` sin `productos:gestionar`/`compras:gestionar`; `promociones` admite `PUT /{id}` sin cambiar `tipo`                           |
| **`stock`**               | `/api/stock/*`                                                                         | `/admin/stock` (kardex, mermas, ajustes)                                                                                                                             | `productos:ver` · `productos:gestionar`                                                                                                                                  | Sin `PUT`/`DELETE` (kardex inmutable)                                                                                                        |
| **`clientes`**            | `/api/clientes/*`, `/api/cobros-cliente/*`                                             | `/admin/clientes`, `/pos/cobros`                                                                                                                                     | Lectura: `clientes:gestionar`, `clientes:cobrar` o `ventas:crear` · edición `clientes:gestionar` · cobros `clientes:cobrar`                                              | —                                                                                                                                            |
| **`proveedores`**         | `/api/proveedores/*`                                                                   | `/admin/proveedores`                                                                                                                                                 | `proveedores:gestionar` · lectura también `compras:gestionar`                                                                                                            | —                                                                                                                                            |
| **`compras`**             | `/api/compras/*`                                                                       | `/admin/compras`, `/admin/compras/nueva`                                                                                                                             | `compras:gestionar`                                                                                                                                                      | —                                                                                                                                            |
| **`ventas`**              | `/api/ventas/*`, `/api/devoluciones/*`, `/api/reportes/ventas/*`                       | `/pos`, `/admin/ventas`, `/admin/devoluciones`, `/admin/reportes/liquidacion-rubros`                                                                                 | `ventas:crear` · `ventas:ver` · `ventas:anular` · `devoluciones:crear` · `liquidacion-rubros`: `contabilidad:gestionar` o `cajas:auditar`                                | `GET /api/ventas` recibe `OffsetDateTime` ISO-8601 (`desde`/`hasta`); `devoluciones` y `liquidacion-rubros` usan `LocalDate` (`YYYY-MM-DD`). `venta_items.promocion_nombre` guarda el snapshot (V11) |
| **`contabilidad`**        | `/api/contabilidad/*`, `/api/reportes/contabilidad/*`                                  | `/admin/contabilidad/plan-cuentas`, `/admin/contabilidad/fondos`, `/admin/contabilidad/asientos`, `/admin/contabilidad/libros`, `/admin/contabilidad/reconciliacion` | `contabilidad:gestionar` · lectura `cuentas-fondo` también `cajas:operar`, `cajas:gestionar`, `compras:gestionar` y `clientes:cobrar` · reconciliación: rol `SUPERADMIN` | Plan de cuentas en singular (`/api/contabilidad/cuentas-contable`). `cuentas-fondo` omite `saldoActual` sin auditoría/gestión. `asientos` solo tiene `POST` (se consultan en `libro-diario`)        |

---

## 5. Reglas de Funcionamiento e Integración con el Backend

### A. Jerarquía de dependencias unidireccional
* **`shared/`** no importa nada de `features/` ni de `app/`.
* **`features/*`** solo importa desde `shared/` o desde su propia carpeta. Si un feature necesita datos de otro dominio (por ejemplo, `ventas` necesita listar `medios-pago` o buscar `clientes`), consume exclusivamente los **hooks/tipos exportados en el `index.ts` público** del otro feature, nunca sus componentes internos ni estado privado.
* **`app/`** ensambla el router, los layouts y los providers globales consumiendo las páginas de `features/`.

### B. Separación estricta de estado
* **Server State (TanStack Query):** catálogos, saldos, sesiones activas, reportes, perfil `/api/auth/me` y `/api/configuracion`. Cada mutación invalida únicamente las `queryKey` afectadas (ej. confirmar una venta invalida `['productos']`, `['ventas']`, `['clientes']` y `['cuentas-fondo']`).
* **Client/UI State (React state / hooks locales):** carrito del mostrador en curso, filtros de tablas, modales abiertos y cálculo local del vuelto en efectivo.

### C. Autenticación y Mutex de Refresh Token (`RN-SEG-06`)
El backend rota el *Refresh Token* en cada uso y **revoca todas las sesiones activas del usuario** si detecta la reutilización de un token ya consumido. Por esta razón:
* El interceptor de respuestas de Axios mantiene una única promesa compartida (`refreshPromise`) cuando recibe `401 Unauthorized`.
* **Exclusión obligatoria:** las rutas `/auth/login`, `/auth/refresh` y `/auth/logout` no deben disparar el reintento con mutex al recibir `401`, evitando bucles o redirecciones indebidas cuando fallan credenciales.
* Si múltiples peticiones paralelas vencen al mismo tiempo, solo la primera invoca `POST /api/auth/refresh`; las demás esperan a que resuelva y reintentan con el nuevo `accessToken`.
* Si el refresh falla con `401` (sesión expirada, revocada o usuario desactivado por `RN-SEG-03`), se limpia el estado de sesión y se redirige a `/login`.

### D. Reglas operativas del POS y contratos de error
* **Fuente única de cálculo (`CU-VEN-04`):** el frontend **nunca** replica la lógica de promociones, combos, precios especiales por bulto ni recargos/descuentos por medio de pago. Mientras el cajero escanea ítems, consulta `POST /api/ventas/simular` con `pagos` omitido o vacío; recién envía `pagos` cuando el desglose base está completo (ya que el backend rechaza con `422` si la suma de `montoBase` no iguala `subtotal`).

* **Idempotencia por intento (`RN-SEG-07`):** en las 6 operaciones mutables con `idempotencyKey` (ventas, devoluciones, cobros a clientes, compras, pagos a proveedores y movimientos de fondo), el hook `useIdempotencyKey` genera un UUID y lo conserva estable durante reintentos de red o doble clic; solo genera uno nuevo tras un `201` exitoso o al editar el payload. *(Nota LAN HTTP: `crypto.randomUUID()` solo funciona en `https://` o `localhost`; incluir fallback con `crypto.getRandomValues` o el paquete `uuid` para evitar `TypeError` si se accede por IP privada sin HTTPS).*

* **Arqueo ciego (`RN-CAJ-03`) y apertura (`RN-CAJ-08`):** la pantalla de apertura precarga `saldoActual` del fondo de la caja (devuelto en `CajaListResponse` y `CajaDetailResponse` junto con `cuentaFondoId`); la pantalla de cierre solicita únicamente `efectivoDeclarado` sin mostrar esperado ni diferencia.

* **Autorización en UI (`RN-SEG-01`, `RN-PRO-07`):** toda visibilidad de menú o acción se controla con `<Can permission="...">` / `usePermission(...)` leyendo el array `permisos` de `/api/auth/me` (ej. el toggle `omitirAjuste` se muestra solo con `cajas:gestionar` o `ventas:anular`). Además, `<Can>` y `usePermission` deben soportar validación por rol (ej. `role="SUPERADMIN"`) leyendo el array `roles` sin prefijo `ROLE_` para vistas como reconciliación.

* **Manejo unificado de `ApiErrorResponse`:**
  * `400 Bad Request` con `fieldErrors` → se mapea directo a los inputs de React Hook Form.
  * `409 Conflict` / `422 Unprocessable Content` → toast o alerta visible con `message` del backend **sin limpiar** el carrito ni el formulario.
  * `403 Forbidden` → aviso de permisos insuficientes sin cerrar sesión.
  
* **Impresión térmica local:** el comprobante post-cobro se renderiza en `TicketImprimible.tsx` combinando `VentaResponse` (con `cajaNombre` y `clienteNombre`) + `ConfiguracionLocalResponse` cacheada y se imprime vía `window.print()` con CSS `@media print`.