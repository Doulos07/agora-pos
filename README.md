# Ágora POS

Sistema de punto de venta, cajas, inventario, cuentas corrientes, compras y contabilidad de doble entrada pensado para comercios minoristas en red local.

## Stack

- **Backend (`backend/`):** Spring Boot, Java 21, PostgreSQL 17, Flyway, JWT + rotación de refresh tokens.
- **Frontend (`frontend/`):** React 19, TypeScript estricto, Vite, Tailwind CSS v4, shadcn/ui (Base UI), TanStack Query, TanStack Table v9, React Hook Form + Zod, Recharts.
- **Documentación funcional (`docs/`):** reglas de negocio, casos de uso y arquitectura modular.

## Puesta en marcha rápida (desarrollo)

1. Copiá el archivo de entorno y generá un secreto JWT:
   ```bash
   cp .env.example .env
   openssl rand -base64 64 | tr -d '\n'
   ```
   Pegá el resultado en `JWT_SECRET` dentro de `.env` y elegí `DB_PASSWORD`.

2. Levantá PostgreSQL y el backend:
   ```bash
   docker compose up -d --build
   ```
   - Backend: `http://localhost:8080`
   - Healthcheck: `http://localhost:8080/actuator/health`
   - Swagger UI (solo perfil `default`): `http://localhost:8080/swagger-ui.html`
   - Postgres en el host: `localhost:5433` (evita chocar con un Postgres local en `5432`).

3. Levantá el frontend con `pnpm`:
   ```bash
   pnpm --dir frontend install
   pnpm --dir frontend run dev
   ```
   Abrí `http://localhost:5173`. Vite proxya `/api` hacia `http://localhost:8080`.

### Usuarios de demostración (`APP_SEED_DEMO=true` en perfil `default`)

| Rol | Email | Contraseña |
| --- | --- | --- |
| `SUPERADMIN` | `admin@agora.local` | `password` |
| `SUPERVISOR` | `supervisor@agora.local` | `supervisor123` |
| `VENDEDOR` | `vendedor@agora.local` | `vendedor123` |

## Despliegue en red local (perfil `prod`)

En `.env` configurá:
```env
SPRING_PROFILES_ACTIVE=prod
SWAGGER_ENABLED=false
APP_SEED_DEMO=false
FRONTEND_PORT=8081
CORS_ALLOWED_ORIGINS=http://localhost:8081,http://<IP_DEL_SERVIDOR>:8081
```
*(En perfil `prod`, Swagger UI / `/v3/api-docs` y el seed demo quedan desactivados automáticamente.)*

Levantá todo el stack (PostgreSQL + Backend + Frontend en Nginx):
```bash
docker compose --profile full up -d --build
```
El frontend sirve el SPA en `http://<IP_DEL_SERVIDOR>:8081` y proxea `/api` al contenedor `backend`.

> **Nota sobre LAN HTTP:** `useIdempotencyKey` incluye fallback con `crypto.getRandomValues` para funcionar en `http://` sin TLS dentro de la red local.

## Backup y restauración de base de datos

Scripts incluidos en `scripts/`:

```bash
# Generar dump en ./backups/ (rotación automática: 14 días)
./scripts/backup-db.sh

# Restaurar un backup (pide confirmación; usar FORCE=1 para automatizar)
./scripts/restore-db.sh backups/agora_db_YYYYMMDD_HHMMSS.dump
```

Ejemplo de `cron` diario a las 02:30 (en el servidor del local):
```cron
30 2 * * * cd /ruta/a/agora-pos && ./scripts/backup-db.sh >> /var/log/agora-backup.log 2>&1
```

## Impresión térmica (`58mm` / `80mm`)

Los tickets (`TicketImprimible.tsx`) y las etiquetas de góndola (`EtiquetasModal.tsx`) usan `@media print` vía `window.print()`.

Para evitar que el navegador muestre el diálogo de impresión en cada venta:
1. Configurá la ticketera térmica como **impresora predeterminada** del sistema operativo.
2. En el diálogo de impresión, definí una vez el tamaño de papel (`58mm` o `80mm`), **márgenes: Ninguno** y desactivá **Encabezados y pies de página**.
3. Creá un acceso directo del navegador para el mostrador con modo kiosk printing:
   - **Chromium / Chrome:** `google-chrome --kiosk-printing --app=http://<IP_DEL_SERVIDOR>:8081/pos`
   - **Edge (Windows):** `msedge.exe --kiosk-printing --app=http://<IP_DEL_SERVIDOR>:8081/pos`

*(Para impresión ESC/POS silenciosa sin navegador, se puede sumar un agente local en la caja a futuro.)*

## Tests y verificación

```bash
# Backend
cd backend && ./mvnw -B test

# Frontend
pnpm --dir frontend run typecheck
pnpm --dir frontend run lint
pnpm --dir frontend exec vitest run
pnpm --dir frontend run build

# E2E con Playwright (requiere backend/DB levantados o los mocks incluidos en las specs)
pnpm --dir frontend run test:e2e
```
