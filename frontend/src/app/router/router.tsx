import { lazy, Suspense, type ComponentType, type ReactNode } from "react";
import { createBrowserRouter, Navigate } from "react-router";
import { LoginPage } from "@/features/auth";
import { setOnSessionExpired } from "@/shared/api/httpClient";
import { RouteErrorView } from "@/shared/components/RouteErrorView";
import { AdminLayout } from "../layouts/AdminLayout";
import { PosLayout } from "../layouts/PosLayout";
import { queryClient } from "../providers/queryClient";
import { NotFoundPage } from "./NotFoundPage";
import { PageFallback } from "./PageFallback";
import { RequireAuth } from "./RequireAuth";
import { RequirePermission } from "./RequirePermission";
import { RoleHomeRedirect } from "./RoleHomeRedirect";

const withSuspense = (element: ReactNode) => (
  <Suspense fallback={<PageFallback />}>{element}</Suspense>
);

const lazyNamed = <T extends Record<string, ComponentType>>(
  loader: () => Promise<T>,
  exportName: keyof T,
) =>
  lazy(async () => {
    const mod = await loader();
    return { default: mod[exportName] as ComponentType };
  });

// POS (carga bajo demanda separada del backoffice pesado)
const PosPage = lazyNamed(
  () => import("@/features/ventas/pages/PosPage"),
  "PosPage",
);
const TurnoCajaPage = lazyNamed(
  () => import("@/features/cajas/pages/TurnoCajaPage"),
  "TurnoCajaPage",
);
const CobrosClientePage = lazyNamed(
  () => import("@/features/clientes/pages/CobrosClientePage"),
  "CobrosClientePage",
);
const PedidosPage = lazyNamed(
  () => import("@/features/pedidos/pages/PedidosPage"),
  "PedidosPage",
);

// General y Ventas Admin
const DashboardPage = lazyNamed(
  () => import("@/features/dashboard/pages/DashboardPage"),
  "DashboardPage",
);
const VentasHistorialPage = lazyNamed(
  () => import("@/features/ventas/pages/VentasHistorialPage"),
  "VentasHistorialPage",
);
const DevolucionesPage = lazyNamed(
  () => import("@/features/ventas/pages/DevolucionesPage"),
  "DevolucionesPage",
);
const LiquidacionRubrosPage = lazyNamed(
  () => import("@/features/ventas/pages/LiquidacionRubrosPage"),
  "LiquidacionRubrosPage",
);

// Sistema y Auth
const ConfiguracionPage = lazyNamed(
  () => import("@/features/configuracion/pages/ConfiguracionPage"),
  "ConfiguracionPage",
);
const UsuariosPage = lazyNamed(
  () => import("@/features/auth/pages/UsuariosPage"),
  "UsuariosPage",
);
const RolesPage = lazyNamed(
  () => import("@/features/auth/pages/RolesPage"),
  "RolesPage",
);
const AuditoriaPage = lazyNamed(
  () => import("@/features/auditoria/pages/AuditoriaPage"),
  "AuditoriaPage",
);

// Cajas
const CajasPage = lazyNamed(
  () => import("@/features/cajas/pages/CajasPage"),
  "CajasPage",
);
const SesionesAdminPage = lazyNamed(
  () => import("@/features/cajas/pages/SesionesAdminPage"),
  "SesionesAdminPage",
);
const MediosPagoPage = lazyNamed(
  () => import("@/features/cajas/pages/MediosPagoPage"),
  "MediosPagoPage",
);
const MovimientosFondoPage = lazyNamed(
  () => import("@/features/cajas/pages/MovimientosFondoPage"),
  "MovimientosFondoPage",
);

// Catálogo y Stock
const ProductosPage = lazyNamed(
  () => import("@/features/catalogo/pages/ProductosPage"),
  "ProductosPage",
);
const ProductosExcelPage = lazyNamed(
  () => import("@/features/catalogo/pages/ProductosExcelPage"),
  "ProductosExcelPage",
);
const CategoriasRubrosPage = lazyNamed(
  () => import("@/features/catalogo/pages/CategoriasRubrosPage"),
  "CategoriasRubrosPage",
);
const PromocionesPage = lazyNamed(
  () => import("@/features/catalogo/pages/PromocionesPage"),
  "PromocionesPage",
);
const StockPage = lazyNamed(
  () => import("@/features/stock/pages/StockPage"),
  "StockPage",
);

// Clientes, Proveedores y Compras
const ClientesPage = lazyNamed(
  () => import("@/features/clientes/pages/ClientesPage"),
  "ClientesPage",
);
const ProveedoresPage = lazyNamed(
  () => import("@/features/proveedores/pages/ProveedoresPage"),
  "ProveedoresPage",
);
const ComprasPage = lazyNamed(
  () => import("@/features/compras/pages/ComprasPage"),
  "ComprasPage",
);
const NuevaCompraPage = lazyNamed(
  () => import("@/features/compras/pages/NuevaCompraPage"),
  "NuevaCompraPage",
);

// Contabilidad
const PlanCuentasPage = lazyNamed(
  () => import("@/features/contabilidad/pages/PlanCuentasPage"),
  "PlanCuentasPage",
);
const CuentasAutomaticasPage = lazyNamed(
  () => import("@/features/contabilidad/pages/CuentasAutomaticasPage"),
  "CuentasAutomaticasPage",
);
const AsientosManualesPage = lazyNamed(
  () => import("@/features/contabilidad/pages/AsientosManualesPage"),
  "AsientosManualesPage",
);
const LibrosContablesPage = lazyNamed(
  () => import("@/features/contabilidad/pages/LibrosContablesPage"),
  "LibrosContablesPage",
);
const CuentasFondoPage = lazyNamed(
  () => import("@/features/contabilidad/pages/CuentasFondoPage"),
  "CuentasFondoPage",
);
const ReconciliacionPage = lazyNamed(
  () => import("@/features/contabilidad/pages/ReconciliacionPage"),
  "ReconciliacionPage",
);

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <LoginPage />,
    errorElement: <RouteErrorView />,
  },
  {
    element: <RequireAuth />,
    errorElement: <RouteErrorView />,
    children: [
      {
        path: "/",
        element: <RoleHomeRedirect />,
      },
      {
        path: "/pos",
        element: <PosLayout />,
        children: [
          {
            element: (
              <RequirePermission
                permission="ventas:crear"
                fallbackPath="/admin"
              />
            ),
            children: [{ index: true, element: withSuspense(<PosPage />) }],
          },
          {
            element: <RequirePermission permission="cajas:operar" fallbackPath="/pos" />,
            children: [
              { path: "turno", element: withSuspense(<TurnoCajaPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="pedidos:gestionar"
                fallbackPath="/pos"
              />
            ),
            children: [
              { path: "pedidos", element: withSuspense(<PedidosPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["clientes:cobrar", "clientes:gestionar"]}
                fallbackPath="/pos"
              />
            ),
            children: [
              { path: "cobros", element: withSuspense(<CobrosClientePage />) },
            ],
          },
        ],
      },
      {
        path: "/admin",
        element: <AdminLayout />,
        children: [
          {
            index: true,
            element: withSuspense(<DashboardPage />),
          },
          {
            element: (
              <RequirePermission
                permission="ventas:ver"
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "ventas", element: withSuspense(<VentasHistorialPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={[
                  "devoluciones:crear",
                  "cajas:auditar",
                  "contabilidad:gestionar",
                ]}
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "devoluciones",
                element: withSuspense(<DevolucionesPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["contabilidad:gestionar", "cajas:auditar"]}
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "reportes/liquidacion-rubros",
                element: withSuspense(<LiquidacionRubrosPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="configuracion:gestionar"
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "configuracion",
                element: withSuspense(<ConfiguracionPage />),
              },
            ],
          },
          {
            element: <RequirePermission permission="usuarios:gestionar" fallbackPath="/admin" />,
            children: [
              { path: "usuarios", element: withSuspense(<UsuariosPage />) },
              { path: "roles", element: withSuspense(<RolesPage />) },
            ],
          },
          {
            element: <RequirePermission permission="auditoria:ver" fallbackPath="/admin" />,
            children: [
              { path: "auditoria", element: withSuspense(<AuditoriaPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["cajas:operar", "cajas:gestionar"]}
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "cajas", element: withSuspense(<CajasPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="cajas:auditar"
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "sesiones", element: withSuspense(<SesionesAdminPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["cajas:gestionar", "cajas:operar", "ventas:crear"]}
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "medios-pago", element: withSuspense(<MediosPagoPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={[
                  "cajas:auditar",
                  "cajas:gestionar",
                  "contabilidad:gestionar",
                ]}
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "movimientos-fondo",
                element: withSuspense(<MovimientosFondoPage />),
              },
            ],
          },
          {
            element: <RequirePermission permission="productos:ver" fallbackPath="/admin" />,
            children: [
              { path: "productos", element: withSuspense(<ProductosPage />) },
              {
                path: "categorias-rubros",
                element: withSuspense(<CategoriasRubrosPage />),
              },
              {
                path: "promociones",
                element: withSuspense(<PromocionesPage />),
              },
              { path: "stock", element: withSuspense(<StockPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="productos:gestionar"
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "productos/excel",
                element: withSuspense(<ProductosExcelPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={[
                  "clientes:gestionar",
                  "clientes:cobrar",
                  "ventas:crear",
                ]}
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "clientes", element: withSuspense(<ClientesPage />) },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["proveedores:gestionar", "compras:gestionar"]}
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "proveedores",
                element: withSuspense(<ProveedoresPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="compras:gestionar"
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "compras", element: withSuspense(<ComprasPage />) },
              {
                path: "compras/nueva",
                element: withSuspense(<NuevaCompraPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                permission="contabilidad:gestionar"
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "contabilidad/plan-cuentas",
                element: withSuspense(<PlanCuentasPage />),
              },
              {
                path: "contabilidad/cuentas-automaticas",
                element: withSuspense(<CuentasAutomaticasPage />),
              },
              {
                path: "contabilidad/asientos",
                element: withSuspense(<AsientosManualesPage />),
              },
              {
                path: "contabilidad/libros",
                element: withSuspense(<LibrosContablesPage />),
              },
            ],
          },
          {
            element: (
              <RequirePermission
                anyPermission={[
                  "contabilidad:gestionar",
                  "cajas:auditar",
                  "cajas:gestionar",
                  "compras:gestionar",
                ]}
                fallbackPath="/admin"
              />
            ),
            children: [
              {
                path: "contabilidad/fondos",
                element: withSuspense(<CuentasFondoPage />),
              },
            ],
          },
          {
            element: <RequirePermission role="SUPERADMIN" fallbackPath="/admin" />,
            children: [
              {
                path: "contabilidad/reconciliacion",
                element: withSuspense(<ReconciliacionPage />),
              },
            ],
          },
        ],
      },
      {
        path: "/configuracion",
        element: <Navigate to="/admin/configuracion" replace />,
      },
    ],
  },
  {
    path: "*",
    element: <NotFoundPage />,
  },
]);

setOnSessionExpired(() => {
  queryClient.clear();
  void router.navigate("/login", { replace: true });
});
