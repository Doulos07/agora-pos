import { createBrowserRouter, Navigate } from "react-router";
import { AuditoriaPage } from "@/features/auditoria";
import { LoginPage, RolesPage, UsuariosPage } from "@/features/auth";
import {
  CajasPage,
  MediosPagoPage,
  MovimientosFondoPage,
  SesionesAdminPage,
  TurnoCajaPage,
} from "@/features/cajas";
import {
  CategoriasRubrosPage,
  ProductosExcelPage,
  ProductosPage,
  PromocionesPage,
} from "@/features/catalogo";
import { ClientesPage, CobrosClientePage } from "@/features/clientes";
import { ComprasPage, NuevaCompraPage } from "@/features/compras";
import { ConfiguracionPage } from "@/features/configuracion";
import { DashboardPage } from "@/features/dashboard";
import { ProveedoresPage } from "@/features/proveedores";
import {
  AsientosManualesPage,
  CuentasAutomaticasPage,
  CuentasFondoPage,
  LibrosContablesPage,
  PlanCuentasPage,
  ReconciliacionPage,
} from "@/features/contabilidad";
import { StockPage } from "@/features/stock";
import {
  LiquidacionRubrosPage,
  PosPage,
  VentasHistorialPage,
} from "@/features/ventas";
import { setOnSessionExpired } from "@/shared/api/httpClient";
import { AdminLayout } from "../layouts/AdminLayout";
import { PosLayout } from "../layouts/PosLayout";
import { queryClient } from "../providers/queryClient";
import { RequireAuth } from "./RequireAuth";
import { RequirePermission } from "./RequirePermission";
import { RoleHomeRedirect } from "./RoleHomeRedirect";

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <LoginPage />,
  },
  {
    element: <RequireAuth />,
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
            children: [{ index: true, element: <PosPage /> }],
          },
          {
            element: <RequirePermission permission="cajas:operar" fallbackPath="/pos" />,
            children: [{ path: "turno", element: <TurnoCajaPage /> }],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["clientes:cobrar", "clientes:gestionar"]}
                fallbackPath="/pos"
              />
            ),
            children: [{ path: "cobros", element: <CobrosClientePage /> }],
          },
        ],
      },
      {
        path: "/admin",
        element: <AdminLayout />,
        children: [
          {
            index: true,
            element: <DashboardPage />,
          },
          {
            element: (
              <RequirePermission
                permission="ventas:ver"
                fallbackPath="/admin"
              />
            ),
            children: [{ path: "ventas", element: <VentasHistorialPage /> }],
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
                element: <LiquidacionRubrosPage />,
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
            children: [{ path: "configuracion", element: <ConfiguracionPage /> }],
          },
          {
            element: <RequirePermission permission="usuarios:gestionar" fallbackPath="/admin" />,
            children: [
              { path: "usuarios", element: <UsuariosPage /> },
              { path: "roles", element: <RolesPage /> },
            ],
          },
          {
            element: <RequirePermission permission="auditoria:ver" fallbackPath="/admin" />,
            children: [{ path: "auditoria", element: <AuditoriaPage /> }],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["cajas:operar", "cajas:gestionar"]}
                fallbackPath="/admin"
              />
            ),
            children: [{ path: "cajas", element: <CajasPage /> }],
          },
          {
            element: (
              <RequirePermission
                permission="cajas:auditar"
                fallbackPath="/admin"
              />
            ),
            children: [{ path: "sesiones", element: <SesionesAdminPage /> }],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["cajas:gestionar", "cajas:operar", "ventas:crear"]}
                fallbackPath="/admin"
              />
            ),
            children: [{ path: "medios-pago", element: <MediosPagoPage /> }],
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
              { path: "movimientos-fondo", element: <MovimientosFondoPage /> },
            ],
          },
          {
            element: <RequirePermission permission="productos:ver" fallbackPath="/admin" />,
            children: [
              { path: "productos", element: <ProductosPage /> },
              { path: "categorias-rubros", element: <CategoriasRubrosPage /> },
              { path: "promociones", element: <PromocionesPage /> },
              { path: "stock", element: <StockPage /> },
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
              { path: "productos/excel", element: <ProductosExcelPage /> },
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
            children: [{ path: "clientes", element: <ClientesPage /> }],
          },
          {
            element: (
              <RequirePermission
                anyPermission={["proveedores:gestionar", "compras:gestionar"]}
                fallbackPath="/admin"
              />
            ),
            children: [{ path: "proveedores", element: <ProveedoresPage /> }],
          },
          {
            element: (
              <RequirePermission
                permission="compras:gestionar"
                fallbackPath="/admin"
              />
            ),
            children: [
              { path: "compras", element: <ComprasPage /> },
              { path: "compras/nueva", element: <NuevaCompraPage /> },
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
                element: <PlanCuentasPage />,
              },
              {
                path: "contabilidad/cuentas-automaticas",
                element: <CuentasAutomaticasPage />,
              },
              {
                path: "contabilidad/asientos",
                element: <AsientosManualesPage />,
              },
              {
                path: "contabilidad/libros",
                element: <LibrosContablesPage />,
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
                element: <CuentasFondoPage />,
              },
            ],
          },
          {
            element: <RequirePermission role="SUPERADMIN" fallbackPath="/admin" />,
            children: [
              {
                path: "contabilidad/reconciliacion",
                element: <ReconciliacionPage />,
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
    element: <Navigate to="/" replace />,
  },
]);

setOnSessionExpired(() => {
  queryClient.clear();
  void router.navigate("/login", { replace: true });
});
