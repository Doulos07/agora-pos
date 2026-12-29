import { createBrowserRouter, Navigate } from "react-router";
import { LoginPage } from "@/features/auth";
import { ConfiguracionPage } from "@/features/configuracion";
import { setOnSessionExpired } from "@/shared/api/httpClient";
import { AdminLayout } from "../layouts/AdminLayout";
import { PosLayout } from "../layouts/PosLayout";
import { queryClient } from "../providers/queryClient";
import { HomePlaceholder } from "./HomePlaceholder";
import { RequireAuth } from "./RequireAuth";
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
            index: true,
            element: <HomePlaceholder />,
          },
        ],
      },
      {
        path: "/admin",
        element: <AdminLayout />,
        children: [
          {
            index: true,
            element: <HomePlaceholder />,
          },
          {
            path: "configuracion",
            element: <ConfiguracionPage />,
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
