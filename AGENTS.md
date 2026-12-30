# AGENTS.md — Ágora POS

Guía operativa y reglas del repositorio `agora-pos`. Mantener este archivo breve; el detalle completo vive en `docs/`.

## 1. Estructura y fuente de verdad

- `backend/` — API REST en Spring Boot (Java 21, PostgreSQL, Flyway, JWT).
- `frontend/` — App web en React 19 + TypeScript + Vite + Tailwind CSS v4 (en construcción).
- `docs/` — Contexto, reglas de negocio (`02 - Reglas de Negocio.md`), casos de uso y arquitectura:
  - `docs/frontend/01-dependencias.md`
  - `docs/frontend/02-arquitectura-modular.md`
  - `docs/frontend/03-Estrategia-testing.md`

Reglas generales:
- **Fuente de verdad:** ante cualquier diferencia entre `docs/` y el código real de `backend/`, mandar el contrato real del backend y señalar la discrepancia.
- **Alcance de cambios:** al trabajar en `frontend/`, no modificar `backend/` salvo pedido explícito.

---

## 2. Arquitectura del frontend (`frontend/`)

- **Organización feature-based** en `src/features/*` espejando el backend (`auth`, `configuracion`, `auditoria`, `cajas`, `catalogo`, `stock`, `clientes`, `proveedores`, `compras`, `ventas`, `contabilidad`), más `src/app/` (providers, router, layouts) y `src/shared/` (api, components, hooks, types, utils).
- **Dependencias unidireccionales:**
  - `shared/` nunca importa desde `features/` ni `app/`.
  - Entre `features/*` solo se importa desde el `index.ts` público del otro feature, nunca desde sus archivos internos.
  - `app/` ensambla páginas, layouts y providers consumiendo `features/`.
- **Separación de estado:**
  - *Server state* exclusivamente en **TanStack Query**, invalidando solo las `queryKey` afectadas tras cada mutación.
  - *Client/UI state* (carrito POS en curso, filtros, modales, vuelto local) en estado/hooks locales de React.
- **TypeScript estricto:** `strict: true`, `noUncheckedIndexedAccess: true` y prohibido `any` (`@typescript-eslint/no-explicit-any: "error"`).
- **Estilo de funciones:** declarar funciones con `const fn = (...) => { ... }` (no usar `function`), y en módulos `*Api.ts` declarar cada función arriba con `const` y exportarlas agrupadas al final (`export const <modulo>Api = { fn1, fn2, ... }`).
- **Stack cerrado:** React 19, React Router, Tailwind CSS v4, shadcn/ui (Base UI), Lucide React, Sonner, Axios, TanStack Query, TanStack Table v9, React Hook Form + Zod, Recharts. No incorporar librerías redundantes.

---

## 3. Contratos e integración con el backend

- **Variables de entorno:** usar únicamente `VITE_API_BASE_URL` (`/api` en desarrollo vía proxy de Vite). Nunca guardar secretos ni credenciales en `VITE_*`.
- **Auth y mutex de Refresh Token (`RN-SEG-06`):**
  - El backend rota refresh tokens en cada uso y revoca todas las sesiones si detecta reutilización.
  - El interceptor de Axios debe mantener una única promesa compartida (`refreshPromise`) ante múltiples `401` concurrentes.
  - Excluir obligatoriamente `/auth/login`, `/auth/refresh` y `/auth/logout` del reintento con mutex.
  - Si el refresh falla con `401`, limpiar sesión y redirigir a `/login`.
- **Fuente única de cálculo (`CU-VEN-04`):**
  - Nunca replicar lógica de promociones, combos, precios por bulto ni recargos/descuentos por medio de pago en JavaScript.
  - Consultar `POST /api/ventas/simular` con `pagos` omitido o vacío mientras se escanean ítems; enviar `pagos` solo cuando el desglose base iguale el subtotal.
- **Idempotencia por intento (`RN-SEG-07`):**
  - En las 6 operaciones mutables con `idempotencyKey` (ventas, devoluciones, cobros a clientes, compras, pagos a proveedores y movimientos de fondo), conservar el UUID durante reintentos de red o doble clic y rotarlo recién tras un `201` o al editar el payload.
  - Incluir fallback con `crypto.getRandomValues` (o `uuid`) porque `crypto.randomUUID()` falla en LAN sobre HTTP sin HTTPS.
- **Manejo unificado de `ApiErrorResponse`:**
  - `400 Bad Request` con `fieldErrors` → mapear directo a inputs con `setError` de React Hook Form.
  - `409 Conflict` / `422 Unprocessable Content` → mostrar toast/alerta con `message` del backend **sin limpiar** el carrito ni el formulario.
  - `403 Forbidden` → mostrar aviso de permisos insuficientes sin cerrar sesión.
- **Fechas y moneda:**
  - Formatear `OffsetDateTime` (ISO-8601 UTC) usando `configuracion_local.zona_horaria` obtenida de la API.
  - Mostrar importes en formato `es-AR` (`$ 1.234,50`).
  - `GET /api/ventas` recibe `desde`/`hasta` como `OffsetDateTime` ISO-8601; el resto de los reportes usan `LocalDate` (`YYYY-MM-DD`).
- **Particularidades de contrato del backend:**
  - `/api/auth/me` devuelve `roles` sin prefijo `ROLE_` (ej. `"SUPERADMIN"`).
  - `/api/promociones` admite `PUT /{id}` para editar datos, reglas y productos (no permite cambiar `tipo`); `venta_items.promocion_nombre` guarda el snapshot histórico para no alterar tickets previos.
  - `/api/stock` y `/api/auditoria` son inmutables (sin `PUT`/`DELETE`).
  - `/api/movimientos-fondo` y `/api/devoluciones` admiten `GET` por rango (`LocalDate`) y `POST` (inmutables, sin `PUT`/`DELETE`). En devoluciones (`V12`), `motivoCategoria` (`DEFECTUOSO`, `VENCIDO`, `DANADO`, `ERROR_VENTA`, `CAMBIO`, `ARREPENTIMIENTO`, `OTRO`) normaliza la causa y es opcional en el `POST` (default `OTRO`); `motivo` conserva el detalle libre. `/api/contabilidad/asientos` solo tiene `POST`.
  - Visibilidad RBAC en respuestas: costos de compra (`precioCompra*`) omitidos sin `productos:gestionar`/`compras:gestionar`; saldos de fondos omitidos sin auditoría/gestión; `saldoActual` de caja con turno abierto omitido sin auditoría/gestión (`RN-CAJ-03`); contrapartida contable en `movimientos-fondo` omitida sin `contabilidad:gestionar`.
  - Cobros a clientes y pagos a proveedores exigen compatibilidad entre `formaPago` y `cuentaFondo.tipo` (`422` si `EFECTIVO` apunta a banco/billetera o viceversa).
  - Plan de cuentas en singular: `/api/contabilidad/cuentas-contable`.

---

## 4. Reglas de UI, POS y RBAC

- **Autorización en UI (`RN-SEG-01`, `RN-PRO-07`):** controlar menús y acciones con `<Can permission="..." role="...">` y `usePermission(...)` leyendo `/api/auth/me`.
- **Arqueo ciego (`RN-CAJ-03`):** en cierre de sesión de caja solicitar únicamente `efectivoDeclarado`; nunca mostrar esperado ni diferencia.
- **Mostrador (`/pos`):** priorizar operación con lector de código de barras USB y atajos de teclado; tratar siempre códigos de barras como `string` para preservar ceros iniciales.
- **Impresión térmica:** renderizar comprobantes en `TicketImprimible.tsx` con CSS `@media print` (`58mm`/`80mm`) vía `window.print()`.

---

## 5. Testing y verificación en `frontend/`

- **Stack:** Vitest + `jsdom` + Testing Library (`user-event`) + MSW (`setupServer`).
- **Aislamiento:** crear un `QueryClient` nuevo por test (`retry: false`, `gcTime: 0`) y ejecutar `server.resetHandlers()` en `afterEach`.
- **No mockear Axios/servicios a mano** en tests de integración: interceptar la red real con MSW.
- **Prioridad de pruebas:** mutex de refresh token (`401`), `useIdempotencyKey`, `PosPage` (simulación, pago mixto, vuelto, errores `409`/`422`), mapeo de `fieldErrors` (`400`), permisos RBAC y arqueo ciego.
- **Verificación:** al cerrar cambios en `frontend/`, ejecutar `pnpm run typecheck` y `pnpm exec vitest run`.
