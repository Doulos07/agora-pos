- **Proyecto:** Ágora POS (`agora-frontend`)
- **Stack:** React 19 · TypeScript · Vite · Tailwind CSS v4
- **Versión del documento:** v1.0
- **Última actualización:** 2026-12-23

## 1. Propósito

Documentar las dependencias elegidas para el frontend y el motivo técnico por el cual se incluye cada una, evitando librerías redundantes y dejando explícito cómo se conectan con la arquitectura modular y las reglas de negocio del backend de Ágora POS.

---

## 2. Dependencias base (Core, Enrutamiento y UI)

| Dependencia | Paquete npm | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **React** | `react` + `react-dom` | Librería base de interfaz declarativa para los dos modos de operación: mostrador rápido (`/pos`) y gestión administrativa (`/admin`). |
| **React Router** | `react-router-dom` | Maneja la navegación entre `PosLayout` y `AdminLayout`, rutas protegidas por sesión activa y guards de permisos granulares (`RN-SEG-01`). |
| **Tailwind CSS v4** | `tailwindcss` + `@tailwindcss/vite` | Estilado utilitario sin CSS global difícil de mantener; permite también definir estilos `@media print` limpios para tickets térmicos de `58mm`/`80mm`. |
| **shadcn/ui (Base UI)** | `@base-ui-components/react` + `class-variance-authority` + `clsx` + `tailwind-merge` | Componentes accesibles y navegables por teclado (diálogos, combobox, popovers, tablas), indispensables para operar el mostrador POS sin depender del mouse. |
| **Lucide React** | `lucide-react` | Set liviano y consistente de íconos vectoriales con *tree-shaking* automático. |
| **Sonner** | `sonner` | Notificaciones no bloqueantes (*toasts*) para respuestas `409 Conflict` y `422 Unprocessable Content` sin perder el estado del formulario ni del carrito activo. |

---

## 3. Dependencias de datos, formularios y reportes

| Dependencia | Paquete npm | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **Axios** | `axios` | Cliente HTTP con interceptores para inyectar el `Bearer` token, serializar la renovación de *Refresh Tokens* con mutex ante `401` concurrentes (`RN-SEG-06`) y descargar binarios `.xlsx` (`responseType: 'blob'`). |
| **TanStack Query** | `@tanstack/react-query` | Gestiona todo el *server state* (caché, reintentos controlados, invalidación automática tras mutaciones) para catálogos, sesiones de caja, reportes y configuración local. |
| **React Hook Form** | `react-hook-form` | Formularios controlados de alto rendimiento sin re-renders innecesarios; permite mapear directo `ApiErrorResponse.fieldErrors` (`400`) sobre cada input con `setError`. |
| **Zod + Resolver** | `zod` + `@hookform/resolvers` | Validación tipada en el cliente espejada con las restricciones `@Valid` del backend (longitudes, decimales por `UnidadMedida`, campos requeridos por `TipoMovimientoFondo` o `TipoPromocion`). |
| **Recharts** | `recharts` | Gráficos responsivos para métricas gerenciales (liquidación por rubros, evolución de ventas y saldos de fondos). |

---

## 4. Dependencias de desarrollo y testing

| Componente | Paquete npm | Por qué se usa en Ágora POS |
| --- | --- | --- |
| **Vite** | `vite` + `@vitejs/plugin-react` | Bundler y servidor de desarrollo con HMR instantáneo y proxy local `/api` hacia Spring Boot (`http://localhost:8080`). |
| **TypeScript** | `typescript` | Tipado estático estricto (`strict: true`, prohibido `any`) para reflejar fielmente los records DTO del backend. |
| **Vitest** | `vitest` + `jsdom` | Runner de tests compatible con la configuración de Vite para pruebas unitarias e integración en memoria. |
| **Testing Library** | `@testing-library/react` + `@testing-library/user-event` + `@testing-library/jest-dom` | Prueba pantallas y componentes como los opera el usuario real (escaneo, atajos de teclado, validaciones y permisos), sin acoplarse a detalles internos. |
| **Mock Service Worker (MSW)** | `msw` | Intercepta llamadas HTTP reales de Axios en los tests de integración para simular respuestas del backend (`200`, `400`, `401`, `403`, `409`, `422`) y probar la rotación de tokens. |

---

## 5. Reglas de configuración clave

- **TypeScript estricto (`tsconfig.json`):** `strict: true`, `noUncheckedIndexedAccess: true` y prohibición de `any` vía ESLint (`@typescript-eslint/no-explicit-any: "error"`).
- **Variables de entorno (`.env.development`, `.env.production`):**
  - `VITE_API_BASE_URL`: URL base del backend (en desarrollo `/api` usando el proxy de Vite para evitar fricción con CORS; en producción LAN la URL/ruta detrás de Nginx).
  - Ningún secreto ni credencial se guarda en variables `VITE_*` (quedan embebidas en el bundle estático).
- **Zona horaria y moneda:** Toda fecha recibida en ISO-8601 UTC (`OffsetDateTime`) se formatea usando `configuracion_local.zona_horaria` obtenida de `GET /api/configuracion-local` (`RN-PRO-01`), y los importes monetarios se muestran en formato `es-AR` (`$ 1.234,50`) sin realizar cálculos de promociones ni recargos en punto flotante de JavaScript (`CU-VEN-04`).

---

| **Dependencia**     | **Paquete npm**                                    | **Documentación oficial**                                                                                                           |
| ------------------- | -------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------- |
| **React**           | `react`, `react-dom`                               | [https://react.dev/reference/react](https://react.dev/reference/react)                                                              |
| **React Router**    | `react-router`                                     | [https://reactrouter.com/](https://reactrouter.com/)                                                                                |
| **Tailwind CSS v4** | `tailwindcss`, `@tailwindcss/vite`                 | [https://tailwindcss.com/docs](https://tailwindcss.com/docs)                                                                        |
| **shadcn/ui**       | CLI (`npx shadcn`)                                 | [https://ui.shadcn.com/docs](https://ui.shadcn.com/docs)                                                                            |
| **Base UI**         | `@base-ui/react`                                   | [https://base-ui.com/](https://base-ui.com/)                                                                                        |
| **Lucide React**    | `lucide-react`                                     | [https://lucide.dev/guide/react/](https://lucide.dev/guide/react/)                                                                  |
| **Sonner**          | `sonner`                                           | [https://sonner.emilkowal.ski/](https://sonner.emilkowal.ski/)                                                                      |
| **Axios**           | `axios`                                            | [https://axios-http.com/docs/intro](https://axios-http.com/docs/intro)                                                              |
| **TanStack Query**  | `@tanstack/react-query`                            | [https://tanstack.com/query/latest/docs/framework/react/overview](https://tanstack.com/query/latest/docs/framework/react/overview)  |
| **React Hook Form** | `react-hook-form`                                  | [https://react-hook-form.com/](https://react-hook-form.com/)                                                                        |
| **Zod + Resolvers** | `zod`, `@hookform/resolvers`                       | [https://zod.dev/](https://zod.dev/) · [https://github.com/react-hook-form/resolvers](https://github.com/react-hook-form/resolvers) |
| **Recharts**        | `recharts`                                         | [https://recharts.github.io/](https://recharts.github.io/)                                                                          |
| **Vite**            | `vite`, `@vitejs/plugin-react`                     | [https://vite.dev/guide/](https://vite.dev/guide/)                                                                                  |
| **TypeScript**      | `typescript`                                       | [https://www.typescriptlang.org/docs/](https://www.typescriptlang.org/docs/)                                                        |
| **Vitest**          | `vitest`, `jsdom`                                  | [https://vitest.dev/guide/](https://vitest.dev/guide/)                                                                              |
| **Testing Library** | `@testing-library/react`, `user-event`, `jest-dom` | [https://testing-library.com/docs/react-testing-library/intro/](https://testing-library.com/docs/react-testing-library/intro/)      |
| **MSW**             | `msw`                                              | [https://mswjs.io/docs/](https://mswjs.io/docs/)                                                                                    |