import { createBrowserRouter, Navigate } from "react-router";
import { LoginPage } from "@/features/auth";
import { ConfiguracionPage } from "@/features/configuracion";
import { setOnSessionExpired } from "@/shared/api/httpClient";
import { AppLayout } from "../layouts/AppLayout";
import { queryClient } from "../providers/queryClient";
import { HomePlaceholder } from "./HomePlaceholder";
import { RequireAuth } from "./RequireAuth";

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <LoginPage />,
  },
  {
    element: <RequireAuth />,
    children: [
      {
        element: <AppLayout />,
        children: [
          {
            path: "/",
            element: <HomePlaceholder />,
          },
          {
            path: "/configuracion",
            element: <ConfiguracionPage />,
          },
        ],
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
