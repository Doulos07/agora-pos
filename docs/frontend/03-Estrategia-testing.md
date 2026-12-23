# Estrategia de Testing del Frontend

- **Proyecto:** Ágora POS (`agora-frontend`)
- **Stack:** React · TypeScript · Vite · Vitest · Testing Library · MSW
- **Documento:** `03-estrategia-testing.md`
- **Versión del documento:** v1.0
- **Última actualización:** 2026-12-23

---

## 1. Propósito

Definir cómo se estructuran y ejecutan las pruebas automatizadas del frontend de **Ágora POS**, asegurando que los flujos críticos de caja, autenticación con rotación de tokens, idempotencia y validaciones de formularios funcionen de forma confiable antes de desplegar en el comercio.

---

## 2. Stack de Testing

### ¿Por qué Vitest + Testing Library + MSW?
* **Vitest + `jsdom`:** reutiliza directamente `vite.config.ts`, alias de rutas (`@/`) y transformación TypeScript sin configuraciones paralelas de Babel/Jest.
* **React Testing Library + `user-event`:** interactúa con botones, inputs y atajos de teclado tal como lo hace el cajero o supervisor, evitando tests frágiles acoplados al estado interno.
* **MSW (Mock Service Worker):** intercepta las peticiones HTTP de Axios a nivel de red en memoria. A diferencia de mockear funciones de servicio, permite probar la cadena real **Componente → TanStack Query → Axios + Interceptores → Manejo de errores JSON**.

---

## 3. Niveles de Testing por Feature

| Nivel | Herramientas | Qué valida |
| --- | --- | --- |
| **1. Tests Unitarios** (`*.test.ts`) | Vitest | Esquemas Zod (bordes de decimales por `UnidadMedida`, campos requeridos por `TipoMovimientoFondo` y `TipoPromocion`), utilidades de formateo monetario/fechas en `zonaHoraria`, cálculo de vuelto en efectivo y el hook `useIdempotencyKey`. |
| **2. Tests de Integración de UI y Red** (`*.test.tsx`) | Vitest · Testing Library · MSW | Flujos completos de pantalla contra handlers MSW: mutex de refresh token ante múltiples `401` simultáneos (`RN-SEG-06`), ocultamiento de acciones por permiso (`RN-SEG-01`), mapeo de `fieldErrors` (`400`) y conservación del carrito ante `409`/`422`, simulación en vivo (`CU-VEN-04`) y arqueo ciego (`RN-CAJ-03`). |
| **3. Verificación manual / E2E puntual** | Backend local (`agora_db`) | Comprobación final de punta a punta con lector de código de barras real, descarga/subida de planillas `.xlsx` y vista previa de impresión térmica (`58mm`/`80mm`). |

### Reglas clave para pruebas limpias
* **QueryClient aislado por test:** cada test crea una instancia nueva de `QueryClient` con `retry: false` y `gcTime: 0` para evitar fugas de caché entre casos.
* **Reset de handlers MSW en `afterEach`:** los overrides puntuales (por ejemplo, forzar un `409` de stock insuficiente o un `401` en refresh) se limpian automáticamente al finalizar cada test con `server.resetHandlers()`.
* **Prioridad de cobertura:** se priorizan los flujos de alto riesgo operativo (interceptor de autenticación, mostrador POS, apertura/cierre de caja, importación Excel y formularios contables) por sobre tests triviales de renderizado estático.

---

## 4. Organización de Carpetas

Los tests se ubican junto al código que prueban (*colocation*) dentro de `src/`, y la infraestructura común vive en `src/test/`:

```text
src/
├── test/
│   ├── setup.ts                         # Configuración de jest-dom y ciclo de vida de MSW
│   ├── renderWithProviders.tsx          # Helper con QueryClient, MemoryRouter y AuthContext
│   └── mocks/
│       ├── server.ts                    # Instancia setupServer de MSW
│       └── handlers/                    # Handlers base por módulo (auth, ventas, cajas, catalogo...)
├── shared/
│   ├── api/
│   │   └── httpClient.test.ts           # Mutex de refresh token (RN-SEG-06) y parseo ApiErrorResponse
│   └── hooks/
│       └── useIdempotencyKey.test.ts    # Persistencia en reintento y rotación tras éxito (RN-SEG-07)
└── features/
    └── ventas/
        ├── schemas/ventas.schemas.test.ts
        └── pages/PosPage.test.tsx       # Escaneo, /simular, pago mixto, vuelto y errores 409/422
```

---

## 5. Ejecución de Pruebas

Desde la raíz del frontend (`frontend/`):

```bash
# Ejecutar toda la suite en modo CI (una sola corrida)
npm test -- --run

# Ejecutar tests de un feature específico en modo watch
npm test -- src/features/ventas

# Verificación de tipos TypeScript estrictos (sin emitir archivos)
npm run typecheck

# Reporte de cobertura
npm run test:coverage
```