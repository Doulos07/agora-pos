import { Navigate, Outlet } from "react-router";
import { useMeQuery } from "@/features/auth";
import { tokenStorage } from "@/shared/api/tokenStorage";

export const RequireAuth = () => {
  const hasToken = Boolean(tokenStorage.getAccessToken());
  const { isLoading, isError } = useMeQuery();

  if (!hasToken) {
    return <Navigate to="/login" replace />;
  }

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background text-sm text-muted-foreground">
        Cargando sesión...
      </div>
    );
  }

  if (isError) {
    tokenStorage.clear();
    return <Navigate to="/login" replace />;
  }

  return <Outlet />;
};
