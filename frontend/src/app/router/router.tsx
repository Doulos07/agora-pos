import { createBrowserRouter, Navigate } from "react-router";
import { LoginPage } from "@/features/auth";
import { setOnSessionExpired } from "@/shared/api/httpClient";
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
        path: "/",
        element: <HomePlaceholder />,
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
